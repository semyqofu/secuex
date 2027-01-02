package com.semyqofu.secuex

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import java.io.File
import java.util.UUID
import androidx.lifecycle.viewModelScope
import com.semyqofu.secuex.asr.AsrFailureReason
import com.semyqofu.secuex.asr.AsrHelperModel
import com.semyqofu.secuex.asr.AsrLanguagePack
import com.semyqofu.secuex.asr.AsrModelStorageState
import com.semyqofu.secuex.asr.TINYASR_LID_MODEL
import com.semyqofu.secuex.asr.TINYASR_PARA_MODEL
import com.semyqofu.secuex.asr.TinyAsrException
import com.semyqofu.secuex.asr.TinyAsrNative
import com.semyqofu.secuex.matrix.AppPreferences
import com.semyqofu.secuex.matrix.CustomChatFolder
import com.semyqofu.secuex.matrix.DEFAULT_DOUBLE_TAP_REACTION
import com.semyqofu.secuex.matrix.DEFAULT_QUICK_REACTIONS
import com.semyqofu.secuex.matrix.MAX_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MIN_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.HomeserverInfo
import com.semyqofu.secuex.matrix.MatrixRepository
import com.semyqofu.secuex.matrix.MatrixSession
import com.semyqofu.secuex.matrix.RoomMembership
import com.semyqofu.secuex.matrix.RoomRenameOutcome
import com.semyqofu.secuex.matrix.RoomStateData
import com.semyqofu.secuex.matrix.RoomSummary
import com.semyqofu.secuex.matrix.SyncStatus
import com.semyqofu.secuex.matrix.TimelineMessage
import com.semyqofu.secuex.matrix.e2ee.E2eeStatusSnapshot
import com.semyqofu.secuex.service.MatrixSyncService
import com.semyqofu.secuex.service.SecuexNotificationHelper
import com.semyqofu.secuex.ui.audio.VoiceRecordingResult
import com.semyqofu.secuex.ui.haptics.HapticStrength
import com.semyqofu.secuex.ui.theme.AccentPreset
import com.semyqofu.secuex.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

sealed interface VoiceTranscriptUiState {
    data object Decoding : VoiceTranscriptUiState
    data class Transcribing(val progress: Float) : VoiceTranscriptUiState
    data class Ready(
        val text: String,
        val languageCode: String,
        val expanded: Boolean = true
    ) : VoiceTranscriptUiState
    data class Error(val message: String) : VoiceTranscriptUiState
}

enum class RoomFilter(@StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    UNREAD(R.string.filter_unread),
    PEOPLE(R.string.filter_people),
    ROOMS(R.string.filter_rooms),
    INVITES(R.string.filter_invites)
}

enum class AuthMode(@StringRes val labelRes: Int) {
    SIGN_IN(R.string.auth_mode_sign_in),
    REGISTER(R.string.auth_mode_register)
}

data class LoginUiState(
    val authMode: AuthMode = AuthMode.SIGN_IN,
    val serverInput: String = "matrix.org",
    val username: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val registrationToken: String = "",
    val isDiscovering: Boolean = false,
    val discoveredServer: HomeserverInfo? = null,
    val isLoggingIn: Boolean = false,
    val errorMessage: String? = null
)

data class MainUiState(
    val session: MatrixSession? = null,
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val preferences: AppPreferences = AppPreferences(),
    val rooms: List<RoomSummary> = emptyList(),
    val allRooms: List<RoomSummary> = emptyList(),
    val unreadTotal: Int = 0,
    val inviteTotal: Int = 0,
    val selectedFilter: RoomFilter = RoomFilter.ALL,
    val selectedFolderId: String? = null,
    val searchQuery: String = "",
    val selectedRoomId: String? = null,
    val activeRoom: RoomStateData? = null,
    val replyingTo: TimelineMessage? = null,
    val editingMessage: TimelineMessage? = null,
    val isLoadingOlder: Boolean = false,
    val isUploadingMedia: Boolean = false,
    val localAvatars: Map<String, String> = emptyMap(),
    val localRoomNames: Map<String, String> = emptyMap(),
    val roomDrafts: Map<String, String> = emptyMap(),
    val downloadedFiles: Map<String, String> = emptyMap(),
    val e2eeStatus: E2eeStatusSnapshot = E2eeStatusSnapshot(),
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SecuexApp
    private val repo: MatrixRepository = app.repository
    private val asrModelManager = app.asrModelManager
    private val asrEngine = app.asrEngine
    private val transcriptStore = app.transcriptStore

    val asrModelState: StateFlow<AsrModelStorageState> = asrModelManager.state
    val isAsrNativeAvailable: Boolean get() = TinyAsrNative.isAvailable

    private val _showAsrPacksSheet = MutableStateFlow(false)
    val showAsrPacksSheet: StateFlow<Boolean> = _showAsrPacksSheet.asStateFlow()

    private val _asrSheetPromptMissing = MutableStateFlow(false)
    val asrSheetPromptMissing: StateFlow<Boolean> = _asrSheetPromptMissing.asStateFlow()

    private val _voiceTranscripts = MutableStateFlow<Map<String, VoiceTranscriptUiState>>(
        transcriptStore.transcripts.value.mapValues { (_, stored) ->
            VoiceTranscriptUiState.Ready(
                text = stored.text,
                languageCode = stored.languageCode,
                expanded = false
            )
        }
    )
    val voiceTranscripts: StateFlow<Map<String, VoiceTranscriptUiState>> = _voiceTranscripts.asStateFlow()

    private val transcriptionJobs = mutableMapOf<String, Pair<Job, AtomicBoolean>>()

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _selectedFilter = MutableStateFlow(RoomFilter.ALL)
    private val _selectedFolderId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedRoomId = MutableStateFlow<String?>(null)
    private val _replyingTo = MutableStateFlow<TimelineMessage?>(null)
    private val _editingMessage = MutableStateFlow<TimelineMessage?>(null)
    private val _isLoadingOlder = MutableStateFlow(false)
    private val _isUploadingMedia = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private var typingStopJob: Job? = null

    private data class NavLocalState(
        val filter: RoomFilter,
        val folderId: String?,
        val query: String,
        val roomId: String?,
        val replyingTo: TimelineMessage?,
        val editingMessage: TimelineMessage?,
        val loadingOlder: Boolean,
        val uploadingMedia: Boolean,
        val localAvatars: Map<String, String>,
        val localRoomNames: Map<String, String>,
        val roomDrafts: Map<String, String>,
        val downloadedFiles: Map<String, String>,
        val e2eeStatus: E2eeStatusSnapshot,
        val snackbar: String?
    )

    private val localNavFlow = combine(
        _selectedFilter,
        _selectedFolderId,
        _searchQuery,
        _selectedRoomId,
        _replyingTo
    ) { filter, folderId, query, roomId, reply ->
        NavLocalState(filter, folderId, query, roomId, reply, null, false, false, emptyMap(), emptyMap(), emptyMap(), emptyMap(), E2eeStatusSnapshot(), null)
    }.combine(_editingMessage) { acc, editing ->
        acc.copy(editingMessage = editing)
    }.combine(_isLoadingOlder) { acc, loadingOlder ->
        acc.copy(loadingOlder = loadingOlder)
    }.combine(_isUploadingMedia) { acc, uploading ->
        acc.copy(uploadingMedia = uploading)
    }.combine(repo.localAvatars) { acc, avatars ->
        acc.copy(localAvatars = avatars)
    }.combine(repo.localRoomNames) { acc, names ->
        acc.copy(localRoomNames = names)
    }.combine(repo.roomDrafts) { acc, drafts ->
        acc.copy(roomDrafts = drafts)
    }.combine(repo.downloadedFiles) { acc, downloads ->
        acc.copy(downloadedFiles = downloads)
    }.combine(repo.e2eeStatus) { acc, e2ee ->
        acc.copy(e2eeStatus = e2ee)
    }.combine(_snackbarMessage) { acc, snack ->
        acc.copy(snackbar = snack)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repo.session,
        repo.storeState,
        repo.syncStatus,
        repo.preferences,
        localNavFlow
    ) { session, store, syncStatus, prefs, nav ->
        val allRooms = store.rooms.values
            .map { room ->
                val overrideName = nav.localRoomNames[room.summary.roomId]
                if (overrideName != null) room.summary.copy(name = overrideName) else room.summary
            }
            .sortedWith(
                compareByDescending<RoomSummary> { it.membership == RoomMembership.INVITE }
                    .thenByDescending { it.lastEventTimestamp }
            )

        val visibleFilters = RoomFilter.entries
            .filter { it.name !in prefs.hiddenFilters }
            .ifEmpty { listOf(RoomFilter.ALL) }
        val activeFolder = nav.folderId?.let { fid ->
            prefs.customFolders.firstOrNull { it.id == fid }
        }
        val effectiveFilter = if (nav.filter in visibleFilters) nav.filter else visibleFilters.first()

        val filtered = allRooms.filter { room ->
            val matchesFilter = if (activeFolder != null) {
                room.roomId in activeFolder.roomIds
            } else {
                when (effectiveFilter) {
                    RoomFilter.ALL -> true
                    RoomFilter.UNREAD -> room.unreadCount > 0 || room.highlightCount > 0
                    RoomFilter.PEOPLE -> room.membership == RoomMembership.JOIN && room.isDirect
                    RoomFilter.ROOMS -> room.membership == RoomMembership.JOIN && !room.isDirect
                    RoomFilter.INVITES -> room.membership == RoomMembership.INVITE
                }
            }
            val matchesQuery = nav.query.isBlank() ||
                room.name.contains(nav.query, ignoreCase = true) ||
                (room.canonicalAlias?.contains(nav.query, ignoreCase = true) == true) ||
                room.lastMessagePreview.contains(nav.query, ignoreCase = true)
            matchesFilter && matchesQuery
        }

        val activeRoom = nav.roomId?.let { id ->
            val raw = store.rooms[id] ?: return@let null
            val overrideName = nav.localRoomNames[id]
            if (overrideName != null) raw.copy(summary = raw.summary.copy(name = overrideName)) else raw
        }
        val unreadTotal = allRooms.count { it.unreadCount > 0 || it.highlightCount > 0 }
        val inviteTotal = allRooms.count { it.membership == RoomMembership.INVITE }

        MainUiState(
            session = session,
            syncStatus = syncStatus,
            preferences = prefs,
            rooms = filtered,
            allRooms = allRooms,
            unreadTotal = unreadTotal,
            inviteTotal = inviteTotal,
            selectedFilter = effectiveFilter,
            selectedFolderId = activeFolder?.id,
            searchQuery = nav.query,
            selectedRoomId = nav.roomId,
            activeRoom = activeRoom,
            replyingTo = nav.replyingTo,
            editingMessage = nav.editingMessage,
            isLoadingOlder = nav.loadingOlder,
            isUploadingMedia = nav.uploadingMedia,
            localAvatars = nav.localAvatars,
            localRoomNames = nav.localRoomNames,
            roomDrafts = nav.roomDrafts,
            downloadedFiles = nav.downloadedFiles,
            e2eeStatus = nav.e2eeStatus,
            snackbarMessage = nav.snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    // Login & registration actions
    fun onAuthModeChanged(mode: AuthMode) {
        _loginState.value = _loginState.value.copy(
            authMode = mode,
            errorMessage = null
        )
    }

    fun onServerInputChanged(value: String) {
        _loginState.value = _loginState.value.copy(
            serverInput = value,
            discoveredServer = null,
            errorMessage = null
        )
    }

    fun onUsernameChanged(value: String) {
        _loginState.value = _loginState.value.copy(username = value, errorMessage = null)
    }

    fun onPasswordChanged(value: String) {
        _loginState.value = _loginState.value.copy(password = value, errorMessage = null)
    }

    fun onConfirmPasswordChanged(value: String) {
        _loginState.value = _loginState.value.copy(confirmPassword = value, errorMessage = null)
    }

    fun onRegistrationTokenChanged(value: String) {
        _loginState.value = _loginState.value.copy(registrationToken = value, errorMessage = null)
    }

    private fun str(@StringRes resId: Int): String {
        val app = getApplication<Application>()
        val locale = resolveAppLocale(repo.preferences.value.languageTag)
        val config = Configuration(app.resources.configuration).apply {
            setLocale(locale)
        }
        return app.createConfigurationContext(config).getString(resId)
    }

    fun probeHomeserver() {
        val input = _loginState.value.serverInput.trim()
        if (input.isBlank()) return
        viewModelScope.launch {
            _loginState.value = _loginState.value.copy(isDiscovering = true, errorMessage = null)
            repo.discoverHomeserver(input)
                .onSuccess { info ->
                    _loginState.value = _loginState.value.copy(
                        isDiscovering = false,
                        discoveredServer = info
                    )
                }
                .onFailure { err ->
                    _loginState.value = _loginState.value.copy(
                        isDiscovering = false,
                        errorMessage = err.message ?: str(R.string.login_err_unreachable)
                    )
                }
        }
    }

    fun signIn() {
        val state = _loginState.value
        if (state.username.isBlank() || state.password.isBlank()) {
            _loginState.value = state.copy(errorMessage = str(R.string.login_err_empty_creds))
            return
        }
        viewModelScope.launch {
            _loginState.value = state.copy(isLoggingIn = true, errorMessage = null)
            val discoveredUrl = state.discoveredServer?.baseUrl
                ?: repo.discoverHomeserver(state.serverInput).getOrNull()?.baseUrl
                ?: normalizeFallbackUrl(state.serverInput)

            repo.login(discoveredUrl, state.username, state.password)
                .onSuccess {
                    _loginState.value = LoginUiState()
                }
                .onFailure { err ->
                    _loginState.value = _loginState.value.copy(
                        isLoggingIn = false,
                        errorMessage = err.message ?: str(R.string.login_err_failed)
                    )
                }
        }
    }

    fun registerAccount() {
        val state = _loginState.value
        if (state.username.isBlank() || state.password.isBlank()) {
            _loginState.value = state.copy(errorMessage = str(R.string.login_err_empty_reg))
            return
        }
        if (state.password != state.confirmPassword) {
            _loginState.value = state.copy(errorMessage = str(R.string.login_err_password_mismatch))
            return
        }
        viewModelScope.launch {
            _loginState.value = state.copy(isLoggingIn = true, errorMessage = null)
            val discovered = state.discoveredServer
                ?: repo.discoverHomeserver(state.serverInput).getOrNull()
            val targetBaseUrl = discovered?.baseUrl ?: normalizeFallbackUrl(state.serverInput)

            repo.register(
                homeserverUrl = targetBaseUrl,
                username = state.username,
                password = state.password,
                registrationToken = state.registrationToken.takeIf { it.isNotBlank() }
            ).onSuccess {
                _loginState.value = LoginUiState()
            }.onFailure { err ->
                _loginState.value = _loginState.value.copy(
                    isLoggingIn = false,
                    discoveredServer = discovered ?: _loginState.value.discoveredServer,
                    errorMessage = err.message ?: str(R.string.login_err_reg_failed)
                )
            }
        }
    }

    suspend fun prepareSsoUrl(): String {
        val state = _loginState.value
        val discoveredUrl = state.discoveredServer?.baseUrl
            ?: runCatching { repo.resolveHomeserverBaseUrl(state.serverInput) }.getOrNull()
            ?: normalizeFallbackUrl(state.serverInput)
        return repo.getSsoRedirectUrl(discoveredUrl)
    }

    fun completeSsoLogin(loginToken: String) {
        viewModelScope.launch {
            val state = _loginState.value
            _loginState.value = state.copy(isLoggingIn = true, errorMessage = null)
            repo.loginWithToken(state.discoveredServer?.baseUrl, loginToken)
                .onSuccess {
                    _loginState.value = LoginUiState()
                }
                .onFailure { err ->
                    _loginState.value = _loginState.value.copy(
                        isLoggingIn = false,
                        errorMessage = err.message ?: str(R.string.login_err_sso_failed)
                    )
                }
        }
    }

    fun startDemoMode() {
        repo.startDemoMode()
        _selectedRoomId.value = null
    }

    // Room list & navigation
    fun selectFilter(filter: RoomFilter) {
        _selectedFolderId.value = null
        _selectedFilter.value = filter
    }

    fun selectFolder(folderId: String) {
        _selectedFolderId.value = folderId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openRoom(roomId: String?) {
        _selectedRoomId.value = roomId
        _replyingTo.value = null
        _editingMessage.value = null
        repo.setActiveRoomId(roomId)
        if (roomId != null) {
            SecuexNotificationHelper.cancelRoomNotification(getApplication(), roomId)
            viewModelScope.launch {
                repo.markRoomAsRead(roomId)
            }
        }
    }

    fun setReplyingTo(message: TimelineMessage?) {
        _editingMessage.value = null
        _replyingTo.value = message
    }

    fun setEditingMessage(message: TimelineMessage?) {
        _replyingTo.value = null
        _editingMessage.value = message
    }

    fun submitEdit(target: TimelineMessage, newBody: String) {
        val roomId = _selectedRoomId.value ?: return
        _editingMessage.value = null
        viewModelScope.launch {
            repo.editMessage(roomId, target, newBody)
                .onFailure {
                    _snackbarMessage.value = it.message ?: str(R.string.msg_edit_failed)
                }
        }
    }

    fun deleteMessage(target: TimelineMessage) {
        val roomId = _selectedRoomId.value ?: return
        viewModelScope.launch {
            repo.deleteMessage(roomId, target)
                .onFailure {
                    _snackbarMessage.value = it.message ?: str(R.string.msg_delete_failed)
                }
        }
    }

    fun republishE2eeKeys() {
        viewModelScope.launch {
            repo.republishE2eeKeys()
                .onSuccess { _snackbarMessage.value = str(R.string.e2ee_keys_uploaded) }
                .onFailure { _snackbarMessage.value = it.message ?: "E2EE key upload failed" }
        }
    }

    fun sendMessage(text: String) {
        val roomId = _selectedRoomId.value ?: return
        if (text.isBlank()) return
        val reply = _replyingTo.value
        _replyingTo.value = null
        typingStopJob?.cancel()
        // Optimistic message is inserted immediately without waiting for typing stop HTTP call
        repo.enqueueTextMessage(roomId, text, reply)
        viewModelScope.launch {
            repo.sendTyping(roomId, false)
        }
    }

    fun retryMessage(message: TimelineMessage) {
        val roomId = _selectedRoomId.value ?: return
        viewModelScope.launch {
            repo.retryFailedMessage(roomId, message)
        }
    }

    fun onComposerTextChanged(text: String) {
        val roomId = _selectedRoomId.value ?: return
        if (_editingMessage.value == null) {
            repo.saveDraft(roomId, text)
        }
        typingStopJob?.cancel()
        if (text.isNotBlank()) {
            typingStopJob = viewModelScope.launch {
                repo.sendTyping(roomId, true)
                delay(5_000)
                repo.sendTyping(roomId, false)
            }
        }
    }

    fun toggleReaction(message: TimelineMessage, emoji: String) {
        val roomId = _selectedRoomId.value ?: return
        repo.enqueueToggleReaction(roomId, message, emoji)
    }

    fun uploadAndSendImage(uri: Uri, caption: String? = null) {
        uploadAttachmentInternal(uri = uri, caption = caption, isImagePicker = true)
    }

    fun uploadAndSendFile(uri: Uri, caption: String? = null) {
        uploadAttachmentInternal(uri = uri, caption = caption, isImagePicker = false)
    }

    fun sendVoiceRecording(recording: VoiceRecordingResult) {
        val roomId = _selectedRoomId.value ?: return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            val result = withContext(Dispatchers.IO) {
                repo.sendVoiceMessage(
                    roomId = roomId,
                    bytes = recording.bytes,
                    durationMs = recording.durationMs,
                    waveform = recording.waveform,
                    localFilePath = recording.file.absolutePath
                )
            }
            _isUploadingMedia.value = false
            result.onFailure {
                _snackbarMessage.value = it.message ?: str(R.string.msg_voice_failed)
            }
        }
    }

    suspend fun resolveAudioFileForPlayback(message: TimelineMessage, context: Context): File? {
        return withContext(Dispatchers.IO) {
            repo.resolveFileForViewing(message, context.cacheDir, context.contentResolver).getOrNull()
        }
    }

    private fun uploadAttachmentInternal(uri: Uri, caption: String?, isImagePicker: Boolean) {
        val roomId = _selectedRoomId.value ?: return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            val result = withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                val defaultMime = if (isImagePicker) "image/jpeg" else "application/octet-stream"
                val mime = resolver.getType(uri) ?: defaultMime
                val fallbackName = if (isImagePicker) {
                    "photo_${System.currentTimeMillis()}.jpg"
                } else {
                    "file_${System.currentTimeMillis()}"
                }
                val rawFilename = queryFileName(uri) ?: fallbackName
                val filename = if (rawFilename.contains('.') && !rawFilename.endsWith('.')) {
                    rawFilename
                } else {
                    val ext = MimeTypeMap.getSingleton()
                        .getExtensionFromMimeType(mime.substringBefore(';').trim())
                        ?.takeIf { it.isNotBlank() }
                    if (ext != null) "$rawFilename.$ext" else rawFilename
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected file")
                if (isImagePicker) {
                    repo.sendImageMessage(
                        roomId = roomId,
                        bytes = bytes,
                        mimeType = mime,
                        filename = filename,
                        localPreviewUri = uri.toString(),
                        caption = caption
                    )
                } else {
                    val msgType = when {
                        mime.startsWith("audio/") -> "m.audio"
                        mime.startsWith("video/") -> "m.video"
                        else -> "m.file"
                    }
                    repo.sendFileMessage(
                        roomId = roomId,
                        msgType = msgType,
                        bytes = bytes,
                        mimeType = mime,
                        filename = filename,
                        localPreviewUri = uri.toString(),
                        caption = caption
                    )
                }
            }
            _isUploadingMedia.value = false
            result.onFailure {
                val fallback = str(if (isImagePicker) R.string.msg_image_failed else R.string.msg_file_failed)
                _snackbarMessage.value = it.message ?: fallback
            }
        }
    }

    fun downloadFileToDownloads(message: TimelineMessage, context: Context, openIfAlreadyDownloaded: Boolean = true) {
        viewModelScope.launch {
            if (openIfAlreadyDownloaded) {
                val existingUri = resolveAlreadyDownloadedUri(message, context)
                if (existingUri != null) {
                    val exactName = repo.buildExactFilename(message)
                    launchViewIntent(existingUri, resolveEffectiveMime(exactName, message.mediaMimeType), exactName, context)
                    return@launch
                }
            }

            val res = repo.downloadMediaBytes(message, context.contentResolver)
            res.onSuccess { (exactFilename, bytes) ->
                val saveResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val effectiveMime = resolveEffectiveMime(exactFilename, message.mediaMimeType)

                        val savedLocation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val values = ContentValues().apply {
                                put(MediaStore.Downloads.DISPLAY_NAME, exactFilename)
                                put(MediaStore.Downloads.MIME_TYPE, effectiveMime)
                                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Secuex")
                                put(MediaStore.Downloads.IS_PENDING, 1)
                            }
                            val resolver = context.contentResolver
                            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                                ?: error("Could not create Downloads entry")
                            resolver.openOutputStream(itemUri)?.use { out ->
                                out.write(bytes)
                            } ?: error("Could not write file")
                            values.clear()
                            values.put(MediaStore.Downloads.IS_PENDING, 0)
                            resolver.update(itemUri, values, null, null)
                            itemUri.toString()
                        } else {
                            @Suppress("DEPRECATION")
                            val dir = File(
                                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                "Secuex"
                            ).apply { mkdirs() }
                            val file = File(dir, exactFilename)
                            file.writeBytes(bytes)
                            file.absolutePath
                        }
                        repo.recordDownloadedFile(message, savedLocation)
                        exactFilename
                    }
                }
                saveResult
                    .onSuccess { savedName ->
                        _snackbarMessage.value = getApplication<Application>().getString(
                            R.string.timeline_file_saved,
                            savedName
                        )
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: str(R.string.timeline_file_download_failed)
                    }
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: str(R.string.timeline_file_download_failed)
            }
        }
    }

    fun openMediaAttachment(message: TimelineMessage, context: Context) {
        viewModelScope.launch {
            val existingUri = resolveAlreadyDownloadedUri(message, context)
            if (existingUri != null) {
                val exactName = repo.buildExactFilename(message)
                launchViewIntent(existingUri, resolveEffectiveMime(exactName, message.mediaMimeType), exactName, context)
                return@launch
            }
            val res = repo.resolveFileForViewing(message, context.cacheDir, context.contentResolver)
            res.onSuccess { file ->
                runCatching {
                    val contentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    launchViewIntent(contentUri, resolveEffectiveMime(file.name, message.mediaMimeType), file.name, context)
                }.onFailure {
                    _snackbarMessage.value = str(R.string.timeline_file_open_failed)
                }
            }.onFailure {
                _snackbarMessage.value = it.message ?: str(R.string.timeline_file_open_failed)
            }
        }
    }

    private suspend fun resolveAlreadyDownloadedUri(message: TimelineMessage, context: Context): Uri? {
        val key = repo.fileDownloadKey(message)
        val saved = repo.downloadedFiles.value[key] ?: return null
        return withContext(Dispatchers.IO) {
            val uri = if (saved.startsWith("content://")) {
                val parsed = Uri.parse(saved)
                val alive = runCatching {
                    context.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false
                }.getOrDefault(false)
                if (alive) parsed else null
            } else {
                val file = File(saved.removePrefix("file://"))
                if (file.exists() && file.length() > 0) {
                    runCatching {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    }.getOrNull()
                } else null
            }
            if (uri == null) {
                repo.removeDownloadedFile(message)
            }
            uri
        }
    }

    private fun resolveEffectiveMime(filename: String, fallbackMime: String?): String {
        val ext = filename.substringAfterLast('.', "").lowercase()
        val mimeFromExt = ext.takeIf { it.isNotBlank() }
            ?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
        return mimeFromExt
            ?: fallbackMime?.substringBefore(';')?.trim()?.takeIf { it.isNotBlank() }
            ?: "application/octet-stream"
    }

    private fun launchViewIntent(uri: Uri, mimeType: String, title: String, context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }.onFailure {
            _snackbarMessage.value = str(R.string.timeline_file_open_failed)
        }
    }

    fun loadOlderMessages() {
        val roomId = _selectedRoomId.value ?: return
        if (_isLoadingOlder.value) return
        viewModelScope.launch {
            _isLoadingOlder.value = true
            repo.loadOlderMessages(roomId)
            _isLoadingOlder.value = false
        }
    }

    fun joinRoom(roomIdOrAlias: String) {
        viewModelScope.launch {
            repo.joinRoom(roomIdOrAlias)
                .onSuccess { joinedId ->
                    _selectedRoomId.value = joinedId
                    _snackbarMessage.value = str(R.string.msg_joined_room)
                }
                .onFailure {
                    _snackbarMessage.value = it.message ?: str(R.string.msg_join_failed)
                }
        }
    }

    fun createRoom(
        name: String?,
        topic: String?,
        isDirect: Boolean,
        inviteUserId: String?,
        enableEncryption: Boolean = isDirect
    ) {
        viewModelScope.launch {
            repo.createRoom(name, topic, isDirect, inviteUserId, enableEncryption)
                .onSuccess { newId ->
                    _selectedRoomId.value = newId
                    _snackbarMessage.value = if (isDirect) str(R.string.msg_dm_started) else str(R.string.msg_room_created)
                }
                .onFailure {
                    _snackbarMessage.value = it.message ?: str(R.string.msg_create_failed)
                }
        }
    }

    fun enableRoomEncryption(roomId: String) {
        viewModelScope.launch {
            repo.enableRoomEncryption(roomId)
                .onSuccess { _snackbarMessage.value = str(R.string.msg_e2ee_enabled) }
                .onFailure { _snackbarMessage.value = it.message ?: str(R.string.msg_create_failed) }
        }
    }

    fun leaveRoom(roomId: String) {
        viewModelScope.launch {
            repo.leaveRoom(roomId)
                .onSuccess {
                    if (_selectedRoomId.value == roomId) {
                        _selectedRoomId.value = null
                    }
                    _snackbarMessage.value = str(R.string.msg_left_room)
                }
                .onFailure {
                    _snackbarMessage.value = it.message ?: str(R.string.msg_leave_failed)
                }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        repo.updatePreferences { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        repo.updatePreferences { it.copy(dynamicColor = enabled) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        repo.updatePreferences { it.copy(accentPreset = preset) }
    }

    fun setLanguageTag(languageTag: String) {
        repo.updatePreferences { it.copy(languageTag = languageTag) }
        SecuexNotificationHelper.ensureChannels(getApplication(), languageTag)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        repo.updatePreferences { it.copy(notificationsEnabled = enabled) }
        if (!enabled) {
            SecuexNotificationHelper.clearAllMessageNotifications(getApplication())
        }
    }

    fun setKeepOnlineInBackground(enabled: Boolean) {
        repo.updatePreferences { it.copy(keepOnlineInBackground = enabled) }
        MatrixSyncService.syncServiceState(
            context = getApplication(),
            session = repo.session.value,
            prefs = repo.preferences.value
        )
    }

    fun setHapticsEnabled(enabled: Boolean) {
        repo.updatePreferences { it.copy(hapticsEnabled = enabled) }
    }

    fun setScrollHapticsEnabled(enabled: Boolean) {
        repo.updatePreferences { it.copy(scrollHapticsEnabled = enabled) }
    }

    fun setScrollHapticStepDp(stepDp: Int) {
        val clamped = stepDp.coerceIn(MIN_SCROLL_HAPTIC_STEP_DP, MAX_SCROLL_HAPTIC_STEP_DP)
        repo.updatePreferences { it.copy(scrollHapticStepDp = clamped) }
    }

    fun setHapticStrength(strength: HapticStrength) {
        repo.updatePreferences { it.copy(hapticStrength = strength) }
    }

    // Voice transcription (TinyASR) actions
    fun setAsrPreferredLanguage(code: String) {
        repo.updatePreferences { it.copy(asrPreferredLanguage = code) }
    }

    fun setAsrAutoDetect(enabled: Boolean) {
        repo.updatePreferences { it.copy(asrAutoDetect = enabled) }
        if (enabled && !asrModelManager.state.value.hasLidModel) {
            asrModelManager.downloadHelper(TINYASR_LID_MODEL)
        }
    }

    fun setAsrParagraphFormatting(enabled: Boolean) {
        repo.updatePreferences { it.copy(asrParagraphFormatting = enabled) }
        if (enabled && !asrModelManager.state.value.hasParaModel) {
            asrModelManager.downloadHelper(TINYASR_PARA_MODEL)
        }
    }

    fun setAsrBeamSize(beam: Int) {
        repo.updatePreferences { it.copy(asrBeamSize = beam.coerceIn(1, 8)) }
    }

    fun downloadAsrPack(pack: AsrLanguagePack) {
        asrModelManager.downloadPack(pack)
    }

    fun cancelAsrDownload(id: String) {
        asrModelManager.cancelDownload(id)
    }

    fun deleteAsrPack(pack: AsrLanguagePack) {
        asrModelManager.deletePack(pack)
        val pref = repo.preferences.value.asrPreferredLanguage
        if (pref.isNotEmpty() && asrModelManager.findDownloadedPackForLanguage(pref) == null) {
            repo.updatePreferences { it.copy(asrPreferredLanguage = "") }
        }
    }

    fun downloadAsrHelper(helper: AsrHelperModel) {
        asrModelManager.downloadHelper(helper)
    }

    fun deleteAsrHelper(helper: AsrHelperModel) {
        asrModelManager.deleteHelper(helper)
    }

    fun openAsrPacksSheet(promptMissing: Boolean = false) {
        _asrSheetPromptMissing.value = promptMissing
        _showAsrPacksSheet.value = true
    }

    fun dismissAsrPacksSheet() {
        _showAsrPacksSheet.value = false
        _asrSheetPromptMissing.value = false
    }

    fun clearAsrError() {
        asrModelManager.clearError()
    }

    fun toggleVoiceTranscriptExpanded(eventId: String) {
        _voiceTranscripts.update { map ->
            val curr = map[eventId] as? VoiceTranscriptUiState.Ready ?: return@update map
            map + (eventId to curr.copy(expanded = !curr.expanded))
        }
    }

    fun clearVoiceTranscript(eventId: String) {
        cancelTranscription(eventId)
        transcriptStore.remove(eventId)
        _voiceTranscripts.update { it - eventId }
    }

    fun cancelTranscription(eventId: String) {
        val entry = synchronized(transcriptionJobs) { transcriptionJobs.remove(eventId) }
        entry?.second?.set(true)
        entry?.first?.cancel()
        val stored = transcriptStore.transcripts.value[eventId]
        _voiceTranscripts.update { map ->
            if (stored != null) {
                map + (eventId to VoiceTranscriptUiState.Ready(stored.text, stored.languageCode, expanded = false))
            } else {
                map - eventId
            }
        }
    }

    fun transcribeVoiceMessage(
        message: TimelineMessage,
        context: Context,
        forceRetry: Boolean = false
    ) {
        val eventId = message.eventId
        val existing = _voiceTranscripts.value[eventId]
        if (!forceRetry && existing is VoiceTranscriptUiState.Ready) {
            toggleVoiceTranscriptExpanded(eventId)
            return
        }
        if (existing is VoiceTranscriptUiState.Decoding || existing is VoiceTranscriptUiState.Transcribing) {
            cancelTranscription(eventId)
            return
        }

        if (!TinyAsrNative.isAvailable) {
            _snackbarMessage.value = str(R.string.asr_native_missing)
            return
        }

        val storage = asrModelManager.state.value
        if (storage.downloadedPackIds.isEmpty() || !storage.hasVadModel) {
            openAsrPacksSheet(promptMissing = true)
            return
        }

        val prefs = repo.preferences.value
        val cancelFlag = AtomicBoolean(false)
        _voiceTranscripts.update { it + (eventId to VoiceTranscriptUiState.Decoding) }

        val job = viewModelScope.launch {
            try {
                val audioFile = withContext(Dispatchers.IO) {
                    repo.resolveFileForViewing(message, context.cacheDir, context.contentResolver).getOrNull()
                }
                if (audioFile == null) {
                    _voiceTranscripts.update {
                        it + (eventId to VoiceTranscriptUiState.Error(str(R.string.asr_error_audio_download)))
                    }
                    return@launch
                }

                val activeRoomName = uiState.value.activeRoom?.summary?.name
                val result = asrEngine.transcribe(
                    audioFile = audioFile,
                    preferredLanguage = prefs.asrPreferredLanguage,
                    autoDetect = prefs.asrAutoDetect,
                    useParagraphs = prefs.asrParagraphFormatting,
                    beamSize = prefs.asrBeamSize,
                    contextTitle = activeRoomName,
                    onStageDecoding = {
                        _voiceTranscripts.update {
                            it + (eventId to VoiceTranscriptUiState.Decoding)
                        }
                    },
                    onProgress = { progress ->
                        _voiceTranscripts.update {
                            it + (eventId to VoiceTranscriptUiState.Transcribing(progress))
                        }
                    },
                    isCancelled = cancelFlag
                )

                result.onSuccess { res ->
                    val text = res.text.ifBlank { str(R.string.asr_empty_speech) }
                    transcriptStore.put(eventId, text, res.languageCode)
                    _voiceTranscripts.update {
                        it + (eventId to VoiceTranscriptUiState.Ready(
                            text = text,
                            languageCode = res.languageCode,
                            expanded = true
                        ))
                    }
                }.onFailure { err ->
                    when (err) {
                        is TinyAsrException -> when (err.reason) {
                            AsrFailureReason.NativeLibraryMissing -> {
                                _voiceTranscripts.update { it - eventId }
                                _snackbarMessage.value = str(R.string.asr_native_missing)
                            }
                            AsrFailureReason.NoPackDownloaded,
                            is AsrFailureReason.LanguagePackMissing -> {
                                _voiceTranscripts.update { it - eventId }
                                openAsrPacksSheet(promptMissing = true)
                            }
                            is AsrFailureReason.Message -> {
                                _voiceTranscripts.update {
                                    it + (eventId to VoiceTranscriptUiState.Error(err.reason.detail))
                                }
                            }
                        }
                        is kotlinx.coroutines.CancellationException -> {
                            // Handled by cancelTranscription
                        }
                        else -> {
                            _voiceTranscripts.update {
                                it + (eventId to VoiceTranscriptUiState.Error(
                                    err.message ?: str(R.string.asr_error_generic)
                                ))
                            }
                        }
                    }
                }
            } finally {
                synchronized(transcriptionJobs) { transcriptionJobs.remove(eventId) }
            }
        }

        synchronized(transcriptionJobs) {
            transcriptionJobs[eventId] = job to cancelFlag
        }
    }

    fun setQuickReactions(reactions: List<String>) {
        val cleaned = reactions
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)
            .ifEmpty { DEFAULT_QUICK_REACTIONS }
        repo.updatePreferences { it.copy(quickReactions = cleaned) }
    }

    fun resetQuickReactions() {
        repo.updatePreferences { it.copy(quickReactions = DEFAULT_QUICK_REACTIONS) }
    }

    fun setDoubleTapReaction(emoji: String) {
        val clean = emoji.trim().ifEmpty { DEFAULT_DOUBLE_TAP_REACTION }
        repo.updatePreferences { it.copy(doubleTapReaction = clean) }
    }

    fun toggleFilterVisibility(filter: RoomFilter) {
        repo.updatePreferences { prefs ->
            val currentHidden = prefs.hiddenFilters
            val nextHidden = if (filter.name in currentHidden) {
                currentHidden - filter.name
            } else {
                val visibleRemaining = RoomFilter.entries.count {
                    it.name !in currentHidden && it != filter
                }
                if (visibleRemaining < 1) return@updatePreferences prefs
                currentHidden + filter.name
            }
            prefs.copy(hiddenFilters = nextHidden)
        }
    }

    fun upsertCustomFolder(
        folderId: String?,
        name: String,
        iconKey: String,
        roomIds: List<String>
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val cleanRoomIds = roomIds.distinct()
        repo.updatePreferences { prefs ->
            val existing = prefs.customFolders
            val updated = if (folderId == null) {
                existing + CustomChatFolder(
                    id = "folder_${UUID.randomUUID().toString().take(8)}",
                    name = trimmedName,
                    iconKey = iconKey,
                    roomIds = cleanRoomIds
                )
            } else {
                val index = existing.indexOfFirst { it.id == folderId }
                if (index < 0) {
                    existing + CustomChatFolder(
                        id = folderId,
                        name = trimmedName,
                        iconKey = iconKey,
                        roomIds = cleanRoomIds
                    )
                } else {
                    existing.toMutableList().apply {
                        set(
                            index,
                            CustomChatFolder(
                                id = folderId,
                                name = trimmedName,
                                iconKey = iconKey,
                                roomIds = cleanRoomIds
                            )
                        )
                    }
                }
            }
            prefs.copy(customFolders = updated)
        }
    }

    fun deleteCustomFolder(folderId: String) {
        if (_selectedFolderId.value == folderId) {
            _selectedFolderId.value = null
        }
        repo.updatePreferences { prefs ->
            prefs.copy(customFolders = prefs.customFolders.filterNot { it.id == folderId })
        }
    }

    fun updateMyAvatar(uri: Uri) {
        viewModelScope.launch {
            _isUploadingMedia.value = true
            val result = withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val filename = queryFileName(uri) ?: "avatar_${System.currentTimeMillis()}.jpg"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected image")
                repo.updateMyAvatar(bytes, mime, filename)
            }
            _isUploadingMedia.value = false
            result
                .onSuccess { msg -> _snackbarMessage.value = msg }
                .onFailure { err -> _snackbarMessage.value = err.message ?: str(R.string.msg_avatar_failed) }
        }
    }

    fun updateMyDisplayName(newName: String) {
        viewModelScope.launch {
            repo.updateMyDisplayName(newName)
                .onSuccess { msg -> _snackbarMessage.value = msg }
                .onFailure { err -> _snackbarMessage.value = err.message ?: str(R.string.msg_name_failed) }
        }
    }

    fun updateRoomAvatar(roomId: String, uri: Uri, localOnly: Boolean = false) {
        viewModelScope.launch {
            _isUploadingMedia.value = true
            val result = withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val filename = queryFileName(uri) ?: "room_avatar_${System.currentTimeMillis()}.jpg"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected image")
                repo.updateRoomAvatar(roomId, bytes, mime, filename, localOnly)
            }
            _isUploadingMedia.value = false
            result
                .onSuccess { msg -> _snackbarMessage.value = msg }
                .onFailure { err -> _snackbarMessage.value = err.message ?: str(R.string.msg_room_avatar_failed) }
        }
    }

    fun clearLocalRoomAvatar(roomId: String) {
        repo.clearLocalAvatar(roomId)
        _snackbarMessage.value = str(R.string.msg_local_room_avatar_removed)
    }

    fun updateRoomName(roomId: String, newName: String, localOnly: Boolean) {
        viewModelScope.launch {
            repo.updateRoomName(roomId, newName, localOnly)
                .onSuccess { outcome ->
                    _snackbarMessage.value = str(
                        when (outcome) {
                            RoomRenameOutcome.SAVED_LOCAL -> R.string.msg_room_name_saved_local
                            RoomRenameOutcome.SAVED_GLOBAL -> R.string.msg_room_name_saved_global
                            RoomRenameOutcome.SAVED_LOCAL_NO_PERMISSION -> R.string.msg_room_name_saved_local_fallback
                        }
                    )
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: str(R.string.msg_room_name_failed)
                }
        }
    }

    fun clearLocalRoomName(roomId: String) {
        repo.clearLocalRoomName(roomId)
        _snackbarMessage.value = str(R.string.msg_local_room_name_removed)
    }

    fun retrySync() {
        repo.startSyncLoop()
    }

    fun signOut() {
        viewModelScope.launch {
            _selectedRoomId.value = null
            repo.setActiveRoomId(null)
            SecuexNotificationHelper.clearAllMessageNotifications(getApplication())
            repo.logout()
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun queryFileName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }

    private fun normalizeFallbackUrl(input: String): String {
        val trimmed = input.trim().trimEnd('/')
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed
        else "https://$trimmed"
        val uri = runCatching { Uri.parse(withScheme) }.getOrNull()
        val host = uri?.host
        return if (!host.isNullOrBlank()) {
            val port = if (uri.port != -1) ":${uri.port}" else ""
            "${uri.scheme ?: "https"}://$host$port"
        } else {
            withScheme
        }
    }
}
