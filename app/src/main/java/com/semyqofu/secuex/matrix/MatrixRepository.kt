package com.semyqofu.secuex.matrix

import android.content.ContentResolver
import android.net.Uri
import android.webkit.MimeTypeMap
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.semyqofu.secuex.matrix.e2ee.AttachmentCrypto
import com.semyqofu.secuex.matrix.e2ee.E2eeManager
import com.semyqofu.secuex.matrix.e2ee.E2eeStatusSnapshot
import com.semyqofu.secuex.matrix.e2ee.MissingRoomKey
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

enum class RoomRenameOutcome {
    SAVED_LOCAL,
    SAVED_GLOBAL,
    SAVED_LOCAL_NO_PERMISSION
}

class MatrixRepository(
    private val storage: SessionStorage,
    private val api: MatrixApiClient = MatrixApiClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _session = MutableStateFlow<MatrixSession?>(storage.loadSession())
    val session: StateFlow<MatrixSession?> = _session.asStateFlow()

    private val _storeState = MutableStateFlow(
        storage.loadStoreSnapshot() ?: MatrixStoreState()
    )
    val storeState: StateFlow<MatrixStoreState> = _storeState.asStateFlow()

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _preferences = MutableStateFlow(storage.loadPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val _localAvatars = MutableStateFlow(storage.loadLocalAvatarsMap())
    val localAvatars: StateFlow<Map<String, String>> = _localAvatars.asStateFlow()

    private val _localRoomNames = MutableStateFlow(storage.loadLocalRoomNamesMap())
    val localRoomNames: StateFlow<Map<String, String>> = _localRoomNames.asStateFlow()

    private val _roomDrafts = MutableStateFlow(storage.loadRoomDraftsMap())
    val roomDrafts: StateFlow<Map<String, String>> = _roomDrafts.asStateFlow()

    private val _downloadedFiles = MutableStateFlow(storage.loadDownloadedFilesMap())
    val downloadedFiles: StateFlow<Map<String, String>> = _downloadedFiles.asStateFlow()

    private val e2ee = E2eeManager(storage, api)
    val e2eeStatus: StateFlow<E2eeStatusSnapshot> = e2ee.status

    private val _incomingEvents = MutableSharedFlow<IncomingNotificationEvent>(extraBufferCapacity = 64)
    val incomingEvents: SharedFlow<IncomingNotificationEvent> = _incomingEvents.asSharedFlow()

    private val notifiedEventIds = LinkedHashSet<String>()
    @Volatile
    private var isAppInForeground: Boolean = false
    @Volatile
    private var activeRoomId: String? = null

    private var syncJob: Job? = null

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
    }

    fun setActiveRoomId(roomId: String?) {
        activeRoomId = roomId
    }

    fun isRoomVisibleToUser(roomId: String): Boolean {
        return isAppInForeground && activeRoomId == roomId
    }

    fun ensureSyncRunning() {
        val activeSession = _session.value ?: return
        if (activeSession.isDemo) return
        if (syncJob?.isActive != true) {
            startSyncLoop()
        }
    }

    fun nudgeSyncOnNetworkAvailable() {
        val activeSession = _session.value ?: return
        if (activeSession.isDemo) return
        if (syncJob?.isActive != true || _syncStatus.value is SyncStatus.Error) {
            startSyncLoop()
        }
    }

    init {
        val currentSession = _session.value
        if (currentSession != null) {
            if (currentSession.isDemo && _storeState.value.rooms.isEmpty()) {
                _storeState.value = DemoMatrixData.createInitialStore()
            } else if (!currentSession.isDemo) {
                startSyncLoop()
            }
        }
    }

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_preferences.value)
        _preferences.value = next
        storage.savePreferences(next)
    }

    suspend fun resolveHomeserverBaseUrl(serverInput: String): String =
        api.resolveHomeserverBaseUrl(serverInput)

    suspend fun discoverHomeserver(serverInput: String): Result<HomeserverInfo> = runCatching {
        api.discoverHomeserver(serverInput)
    }

    suspend fun login(homeserverUrl: String, username: String, password: String): Result<MatrixSession> =
        runCatching {
            val newSession = api.loginWithPassword(homeserverUrl, username, password)
            finalizeNewSession(newSession, username.substringBefore(':').removePrefix("@"))
        }

    suspend fun register(
        homeserverUrl: String,
        username: String,
        password: String,
        registrationToken: String?
    ): Result<MatrixSession> = runCatching {
        val newSession = api.registerAccount(homeserverUrl, username, password, registrationToken)
        finalizeNewSession(newSession, username.substringBefore(':').removePrefix("@"))
    }

    fun getSsoRedirectUrl(homeserverUrl: String): String {
        storage.savePendingSsoServer(homeserverUrl)
        return api.buildSsoRedirectUrl(homeserverUrl, "secuex://auth")
    }

    suspend fun loginWithToken(homeserverUrl: String?, loginToken: String): Result<MatrixSession> =
        runCatching {
            val targetServer = homeserverUrl ?: storage.consumePendingSsoServer()
                ?: error("Missing homeserver URL for SSO callback")
            val newSession = api.loginWithToken(targetServer, loginToken)
            finalizeNewSession(newSession, null)
        }

    private suspend fun finalizeNewSession(
        newSession: MatrixSession,
        fallbackName: String?
    ): MatrixSession {
        val profile = runCatching { api.getProfile(newSession) }.getOrNull()
        val enriched = newSession.copy(
            displayName = profile?.first ?: fallbackName ?: newSession.userId.substringBefore(':').removePrefix("@"),
            avatarMxc = profile?.second
        )
        storage.saveSession(enriched)
        _session.value = enriched
        _storeState.value = MatrixStoreState()
        startSyncLoop()
        return enriched
    }

    fun startDemoMode() {
        syncJob?.cancel()
        val demoSession = DemoMatrixData.createDemoSession()
        val demoStore = DemoMatrixData.createInitialStore()
        storage.saveSession(demoSession)
        storage.saveStoreSnapshot(demoStore)
        _session.value = demoSession
        _storeState.value = demoStore
        _syncStatus.value = SyncStatus.Live
    }

    fun startSyncLoop() {
        val activeSession = _session.value ?: return
        if (activeSession.isDemo) {
            _syncStatus.value = SyncStatus.Live
            return
        }
        syncJob?.cancel()
        syncJob = scope.launch {
            var backoffMs = 1_500L
            var sinceToken = _storeState.value.nextBatch ?: activeSession.nextBatch

            // Refresh profile in background
            runCatching { api.getProfile(activeSession) }.onSuccess { (name, avatar) ->
                if (name != null || avatar != null) {
                    val updated = activeSession.copy(
                        displayName = name ?: activeSession.displayName,
                        avatarMxc = avatar ?: activeSession.avatarMxc
                    )
                    _session.value = updated
                    storage.saveSession(updated)
                }
            }

            // Ensure E2EE device keys + initial OTKs are published
            e2ee.ensureInitializedAndUploadKeys(activeSession)
            requestKeysForUndecryptedCache(activeSession)

            while (isActive) {
                val currentSess = _session.value ?: break
                if (sinceToken == null) {
                    _syncStatus.value = SyncStatus.Syncing
                }
                try {
                    val hadSinceToken = sinceToken != null
                    val syncJson = api.sync(
                        session = currentSess,
                        since = sinceToken,
                        timeoutMs = 25_000L,
                        setPresence = "online"
                    )
                    // 1. Feed sync E2EE changes (to-device events, device lists, OTK counts) into OlmMachine
                    val addedRoomKeys = e2ee.processSyncChanges(currentSess, syncJson)
                    // 2. Decrypt any m.room.encrypted timeline events & encrypted attachments
                    preprocessEncryptedTimelineEvents(currentSess, syncJson)

                    val prevState = _storeState.value
                    var capturedNextBatch: String? = null
                    var nextStateSnapshot = prevState
                    _storeState.update { current ->
                        val nextState = MatrixSyncParser.applySyncResponse(
                            current = current,
                            syncJson = syncJson,
                            myUserId = currentSess.userId
                        )
                        capturedNextBatch = nextState.nextBatch
                        nextStateSnapshot = nextState
                        nextState
                    }
                    // 3. Rotate Megolm outbound key if any member left/was banned in an encrypted room
                    //    and track all members of encrypted rooms.
                    handleMembershipCryptoUpdates(currentSess, prevState, nextStateSnapshot)
                    if (hadSinceToken) {
                        emitIncomingNotifications(
                            prevState = prevState,
                            nextState = nextStateSnapshot,
                            myUserId = currentSess.userId
                        )
                    }
                    if (addedRoomKeys) {
                        retryDecryptPendingMessages(currentSess)
                    }
                    sinceToken = capturedNextBatch
                    if (sinceToken != null && currentSess.nextBatch != sinceToken) {
                        val updatedSess = currentSess.copy(nextBatch = sinceToken)
                        _session.value = updatedSess
                        storage.saveSession(updatedSess)
                    }
                    storage.saveStoreSnapshot(_storeState.value)
                    _syncStatus.value = SyncStatus.Live
                    backoffMs = 1_500L
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: MatrixApiException) {
                    android.util.Log.w("SecuexMatrix", "Sync API error ${e.statusCode} (${e.errcode}): ${e.message}")
                    if (e.statusCode == 401 || e.errcode == "M_UNKNOWN_TOKEN") {
                        _syncStatus.value = SyncStatus.Error("Session expired. Please sign in again.")
                        break
                    }
                    _syncStatus.value = SyncStatus.Error(e.message)
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(20_000L)
                } catch (e: Exception) {
                    android.util.Log.w("SecuexMatrix", "Sync error ${e::class.java.name}: ${e.message}", e)
                    _syncStatus.value = SyncStatus.Error(e.message ?: "Network error")
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(20_000L)
                }
            }
        }
    }

    fun enqueueTextMessage(roomId: String, body: String, replyTo: TimelineMessage? = null) {
        val currentSession = _session.value ?: return
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return

        val txnId = "secuex_${UUID.randomUUID()}"
        val localEventId = "local_$txnId"
        val optimistic = TimelineMessage(
            eventId = localEventId,
            roomId = roomId,
            senderId = currentSession.userId,
            senderName = currentSession.displayName ?: currentSession.userId.substringBefore(':').removePrefix("@"),
            senderAvatarMxc = currentSession.avatarMxc,
            timestamp = System.currentTimeMillis(),
            body = trimmed,
            msgType = "m.text",
            replyToEventId = replyTo?.eventId,
            replyToSenderName = replyTo?.senderName,
            replyToBody = replyTo?.body,
            deliveryStatus = if (currentSession.isDemo) DeliveryStatus.SENT else DeliveryStatus.SENDING,
            localTxnId = txnId
        )

        // Insert into StateFlow synchronously on caller thread so UI shows it immediately
        appendOrReplaceLocalMessage(roomId, optimistic)
        clearDraft(roomId)

        if (currentSession.isDemo) {
            simulateDemoReplyIfApplicable(roomId, trimmed)
            return
        }

        scope.launch {
            try {
                val realEventId = sendTextPayload(currentSession, roomId, txnId, trimmed, replyTo)
                updateLocalMessage(roomId, localEventId) {
                    it.copy(eventId = realEventId, deliveryStatus = DeliveryStatus.SENT)
                }
            } catch (_: Exception) {
                updateLocalMessage(roomId, localEventId) {
                    it.copy(deliveryStatus = DeliveryStatus.FAILED)
                }
            }
        }
    }

    private suspend fun sendTextPayload(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        body: String,
        replyTo: TimelineMessage?
    ): String {
        val room = _storeState.value.rooms[roomId]
        return if (room?.summary?.isEncrypted == true) {
            val innerContent = buildTextMessageContent(body, replyTo)
            val encryptedJson = e2ee.encryptRoomEventJson(
                session = session,
                roomId = roomId,
                memberUserIds = room.members.keys.toList(),
                innerType = "m.room.message",
                innerContent = innerContent
            )
            api.sendEncryptedRoomEventRaw(session, roomId, txnId, encryptedJson)
        } else {
            api.sendTextMessage(session, roomId, txnId, body, replyTo)
        }
    }

    suspend fun republishE2eeKeys(): Result<Unit> {
        val currentSession = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        val trackedUsers = _storeState.value.rooms.values
            .filter { it.summary.isEncrypted }
            .flatMap { it.members.keys }
            .distinct()
        return e2ee.ensureInitializedAndUploadKeys(currentSession, refreshTrackedUsers = trackedUsers)
    }

    private suspend fun handleMembershipCryptoUpdates(
        session: MatrixSession,
        prevState: MatrixStoreState,
        nextState: MatrixStoreState
    ) {
        val trackedUsers = mutableSetOf<String>()
        for ((roomId, nextRoom) in nextState.rooms) {
            if (!nextRoom.summary.isEncrypted) continue
            trackedUsers.addAll(nextRoom.members.keys)
            val prevRoom = prevState.rooms[roomId] ?: continue
            val removedMembers = prevRoom.members.keys - nextRoom.members.keys
            if (removedMembers.isNotEmpty()) {
                e2ee.discardRoomKey(session, roomId)
            }
        }
        if (trackedUsers.isNotEmpty()) {
            e2ee.updateTrackedUsers(session, trackedUsers.toList())
        }
    }

    suspend fun editMessage(roomId: String, target: TimelineMessage, newBody: String): Result<Unit> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val clean = newBody.trim()
        require(clean.isNotEmpty())
        updateLocalMessage(roomId, target.eventId) {
            it.copy(body = clean, isEdited = true)
        }
        if (currentSession.isDemo) return@runCatching

        val txnId = "secuex_edit_${UUID.randomUUID()}"
        val room = _storeState.value.rooms[roomId]
        if (room?.summary?.isEncrypted == true) {
            val innerContent = mapOf(
                "msgtype" to "m.text",
                "body" to "* $clean",
                "m.new_content" to mapOf("msgtype" to "m.text", "body" to clean),
                "m.relates_to" to mapOf("rel_type" to "m.replace", "event_id" to target.eventId)
            )
            val encryptedJson = e2ee.encryptRoomEventJson(
                session = currentSession,
                roomId = roomId,
                memberUserIds = room.members.keys.toList(),
                innerType = "m.room.message",
                innerContent = innerContent
            )
            api.sendEncryptedRoomEventRaw(currentSession, roomId, txnId, encryptedJson)
        } else {
            api.editTextMessage(currentSession, roomId, txnId, target.eventId, clean)
        }
    }

    suspend fun deleteMessage(roomId: String, target: TimelineMessage): Result<Unit> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        updateLocalMessage(roomId, target.eventId) {
            it.copy(body = "Message removed", msgType = "m.redacted", mediaMxcUrl = null, localPreviewUri = null)
        }
        if (currentSession.isDemo) return@runCatching
        val txnId = "secuex_del_${UUID.randomUUID()}"
        api.redactEvent(currentSession, roomId, target.eventId, txnId)
    }

    private fun buildTextMessageContent(body: String, replyTo: TimelineMessage?): Map<String, Any> {
        return if (replyTo != null) {
            val fallbackBody = "> <${replyTo.senderId}> ${replyTo.body.lineSequence().firstOrNull().orEmpty()}\n\n$body"
            mapOf(
                "msgtype" to "m.text",
                "body" to fallbackBody,
                "m.relates_to" to mapOf(
                    "m.in_reply_to" to mapOf("event_id" to replyTo.eventId)
                )
            )
        } else {
            mapOf("msgtype" to "m.text", "body" to body)
        }
    }

    private suspend fun preprocessEncryptedTimelineEvents(session: MatrixSession, syncJson: JsonObject) {
        val joinObj = syncJson.getAsJsonObject("rooms")?.getAsJsonObject("join") ?: return
        val missingKeys = mutableListOf<MissingRoomKey>()
        for ((roomId, roomEl) in joinObj.entrySet()) {
            if (!roomEl.isJsonObject) continue
            val timeline = roomEl.asJsonObject.getAsJsonObject("timeline") ?: continue
            val events = timeline.getAsJsonArray("events") ?: continue
            val replaced = JsonArray()
            for (el in events) {
                if (!el.isJsonObject) {
                    replaced.add(el)
                    continue
                }
                val ev = el.asJsonObject
                val type = ev.get("type")?.asString
                if (type == "m.room.encrypted") {
                    val decrypted = e2ee.tryDecryptRoomEvent(session, roomId, ev)
                    if (decrypted != null) {
                        val localMediaPath = e2ee.resolveDecryptedImageFileIfEncrypted(session, decrypted)
                        if (localMediaPath != null) {
                            decrypted.addProperty("local_decrypted_path", localMediaPath)
                        }
                        replaced.add(decrypted)
                    } else {
                        extractMissingKeyInfo(roomId, ev)?.let { missingKeys.add(it) }
                        replaced.add(ev)
                    }
                } else {
                    replaced.add(ev)
                }
            }
            timeline.add("events", replaced)
        }
        if (missingKeys.isNotEmpty()) {
            e2ee.requestMissingRoomKeys(session, missingKeys)
        }
    }

    private fun extractMissingKeyInfo(roomId: String, ev: JsonObject): MissingRoomKey? {
        val content = ev.getAsJsonObject("content") ?: return null
        if (content.get("algorithm")?.asString != "m.megolm.v1.aes-sha2") return null
        content.get("session_id")?.asString ?: return null
        return MissingRoomKey(roomId = roomId, eventJson = ev)
    }

    private suspend fun requestKeysForUndecryptedCache(session: MatrixSession) {
        val missing = mutableListOf<MissingRoomKey>()
        for ((roomId, room) in _storeState.value.rooms) {
            for (msg in room.messages) {
                if (msg.msgType == "m.encrypted" && !msg.rawEncryptedJson.isNullOrBlank()) {
                    val ev = runCatching { JsonParser.parseString(msg.rawEncryptedJson).asJsonObject }.getOrNull() ?: continue
                    extractMissingKeyInfo(roomId, ev)?.let { missing.add(it) }
                }
            }
        }
        if (missing.isNotEmpty()) {
            e2ee.requestMissingRoomKeys(session, missing)
        }
    }

    private suspend fun retryDecryptPendingMessages(session: MatrixSession) {
        val roomsSnapshot = _storeState.value.rooms
        val decryptedReplacements = mutableMapOf<String, MutableMap<String, TimelineMessage>>()
        for ((roomId, room) in roomsSnapshot) {
            val existingMap = room.messages.associateBy { it.eventId }
            for (msg in room.messages) {
                if (msg.msgType != "m.encrypted" || msg.rawEncryptedJson.isNullOrBlank()) continue
                val ev = runCatching { JsonParser.parseString(msg.rawEncryptedJson).asJsonObject }.getOrNull() ?: continue
                val decrypted = e2ee.tryDecryptRoomEvent(session, roomId, ev) ?: continue
                e2ee.resolveDecryptedImageFileIfEncrypted(session, decrypted)?.let { path ->
                    decrypted.addProperty("local_decrypted_path", path)
                }
                val parsed = MatrixSyncParser.parseTimelineMessageEvent(
                    roomId = roomId,
                    ev = decrypted,
                    members = room.members,
                    existingMessages = existingMap
                ) ?: continue
                decryptedReplacements.getOrPut(roomId) { mutableMapOf() }[msg.eventId] = parsed
            }
        }
        if (decryptedReplacements.isEmpty()) return

        _storeState.update { state ->
            val nextRooms = state.rooms.toMutableMap()
            for ((roomId, updates) in decryptedReplacements) {
                val room = nextRooms[roomId] ?: continue
                val updatedMsgs = room.messages.map { updates[it.eventId] ?: it }
                val last = updatedMsgs.lastOrNull()
                val updatedSummary = if (last != null && updates.containsKey(last.eventId)) {
                    val preview = when (last.msgType) {
                        "m.image" -> "Photo: ${last.body}".trim()
                        "m.video" -> "Video: ${last.body}".trim()
                        "m.audio" -> "Audio message"
                        else -> last.body
                    }
                    room.summary.copy(
                        lastMessagePreview = preview,
                        lastMessageSender = last.senderName
                    )
                } else {
                    room.summary
                }
                nextRooms[roomId] = room.copy(summary = updatedSummary, messages = updatedMsgs)
            }
            state.copy(rooms = nextRooms)
        }
        storage.saveStoreSnapshot(_storeState.value)
    }

    suspend fun sendTextMessage(roomId: String, body: String, replyTo: TimelineMessage? = null) {
        enqueueTextMessage(roomId, body, replyTo)
    }

    suspend fun retryFailedMessage(roomId: String, failedMessage: TimelineMessage) {
        val currentSession = _session.value ?: return
        if (currentSession.isDemo) return
        val txnId = failedMessage.localTxnId ?: "secuex_${UUID.randomUUID()}"
        updateLocalMessage(roomId, failedMessage.eventId) {
            it.copy(deliveryStatus = DeliveryStatus.SENDING, localTxnId = txnId)
        }
        try {
            val replyTarget = failedMessage.replyToEventId?.let { id ->
                _storeState.value.rooms[roomId]?.messages?.firstOrNull { it.eventId == id }
            }
            val realEventId = sendTextPayload(currentSession, roomId, txnId, failedMessage.body, replyTarget)
            updateLocalMessage(roomId, failedMessage.eventId) {
                it.copy(eventId = realEventId, deliveryStatus = DeliveryStatus.SENT)
            }
        } catch (_: Exception) {
            updateLocalMessage(roomId, failedMessage.eventId) {
                it.copy(deliveryStatus = DeliveryStatus.FAILED)
            }
        }
    }

    suspend fun sendImageMessage(
        roomId: String,
        bytes: ByteArray,
        mimeType: String,
        filename: String,
        localPreviewUri: String? = null,
        caption: String? = null
    ): Result<Unit> = sendMediaAttachment(
        roomId = roomId,
        msgType = "m.image",
        bytes = bytes,
        mimeType = mimeType,
        filename = filename,
        localPreviewUri = localPreviewUri,
        caption = caption
    )

    suspend fun sendFileMessage(
        roomId: String,
        msgType: String,
        bytes: ByteArray,
        mimeType: String,
        filename: String,
        localPreviewUri: String? = null,
        caption: String? = null
    ): Result<Unit> = sendMediaAttachment(
        roomId = roomId,
        msgType = msgType,
        bytes = bytes,
        mimeType = mimeType,
        filename = filename,
        localPreviewUri = localPreviewUri,
        caption = caption
    )

    suspend fun sendVoiceMessage(
        roomId: String,
        bytes: ByteArray,
        durationMs: Long,
        waveform: List<Int>,
        localFilePath: String
    ): Result<Unit> = sendMediaAttachment(
        roomId = roomId,
        msgType = "m.audio",
        bytes = bytes,
        mimeType = "audio/mp4",
        filename = "voice_${System.currentTimeMillis()}.m4a",
        localPreviewUri = localFilePath,
        caption = "Voice message",
        audioDurationMs = durationMs,
        audioWaveform = waveform,
        isVoiceMessage = true
    )

    private suspend fun sendMediaAttachment(
        roomId: String,
        msgType: String,
        bytes: ByteArray,
        mimeType: String,
        filename: String,
        localPreviewUri: String?,
        caption: String?,
        audioDurationMs: Long? = null,
        audioWaveform: List<Int>? = null,
        isVoiceMessage: Boolean = false
    ): Result<Unit> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val txnId = "secuex_${UUID.randomUUID()}"
        val localEventId = "local_$txnId"
        val cleanCaption = caption?.trim()?.takeIf { it.isNotBlank() } ?: filename

        if (currentSession.isDemo) {
            appendOrReplaceLocalMessage(
                roomId,
                TimelineMessage(
                    eventId = localEventId,
                    roomId = roomId,
                    senderId = currentSession.userId,
                    senderName = currentSession.displayName ?: "Alex",
                    timestamp = System.currentTimeMillis(),
                    body = cleanCaption,
                    msgType = msgType,
                    mediaFilename = filename,
                    mediaMimeType = mimeType,
                    mediaSizeBytes = bytes.size.toLong(),
                    audioDurationMs = audioDurationMs,
                    audioWaveform = audioWaveform,
                    isVoiceMessage = isVoiceMessage,
                    deliveryStatus = DeliveryStatus.SENT,
                    localTxnId = txnId,
                    localPreviewUri = localPreviewUri
                )
            )
            return@runCatching
        }

        val optimistic = TimelineMessage(
            eventId = localEventId,
            roomId = roomId,
            senderId = currentSession.userId,
            senderName = currentSession.displayName ?: currentSession.userId,
            timestamp = System.currentTimeMillis(),
            body = cleanCaption,
            msgType = msgType,
            mediaFilename = filename,
            mediaMimeType = mimeType,
            mediaSizeBytes = bytes.size.toLong(),
            audioDurationMs = audioDurationMs,
            audioWaveform = audioWaveform,
            isVoiceMessage = isVoiceMessage,
            deliveryStatus = DeliveryStatus.SENDING,
            localTxnId = txnId,
            localPreviewUri = localPreviewUri
        )
        appendOrReplaceLocalMessage(roomId, optimistic)

        val infoExtras = buildMap<String, Any> {
            if (audioDurationMs != null && audioDurationMs > 0L) {
                put("duration", audioDurationMs)
            }
        }
        val extraContent = buildMap<String, Any> {
            if (isVoiceMessage) {
                put("org.matrix.msc3245.voice", emptyMap<String, Any>())
            }
            if (audioDurationMs != null && audioDurationMs > 0L) {
                put(
                    "org.matrix.msc1767.audio",
                    buildMap<String, Any> {
                        put("duration", audioDurationMs)
                        if (!audioWaveform.isNullOrEmpty()) {
                            put("waveform", audioWaveform)
                        }
                    }
                )
            }
        }

        try {
            val room = _storeState.value.rooms[roomId]
            val (mxcUrl, eventId) = if (room?.summary?.isEncrypted == true) {
                val enc = AttachmentCrypto.encrypt(bytes)
                val uploadedMxc = api.uploadMedia(
                    session = currentSession,
                    bytes = enc.ciphertext,
                    mimeType = "application/octet-stream",
                    filename = "encrypted.bin"
                )
                val filePayload = enc.fileFieldsWithoutUrl + ("url" to uploadedMxc)
                val infoMap = buildMap<String, Any> {
                    put("mimetype", mimeType)
                    put("size", bytes.size.toLong())
                    putAll(infoExtras)
                }
                val innerContent = buildMap<String, Any> {
                    put("msgtype", msgType)
                    put("body", cleanCaption)
                    put("filename", filename)
                    put("info", infoMap)
                    put("file", filePayload)
                    putAll(extraContent)
                }
                val encryptedJson = e2ee.encryptRoomEventJson(
                    session = currentSession,
                    roomId = roomId,
                    memberUserIds = room.members.keys.toList(),
                    innerType = "m.room.message",
                    innerContent = innerContent
                )
                val eid = api.sendEncryptedRoomEventRaw(currentSession, roomId, txnId, encryptedJson)
                uploadedMxc to eid
            } else {
                val uploadedMxc = api.uploadMedia(currentSession, bytes, mimeType, filename)
                val eid = api.sendMediaMessage(
                    session = currentSession,
                    roomId = roomId,
                    txnId = txnId,
                    msgType = msgType,
                    filename = filename,
                    mxcUrl = uploadedMxc,
                    mimeType = mimeType,
                    sizeBytes = bytes.size.toLong(),
                    caption = caption,
                    infoExtras = infoExtras,
                    extraContent = extraContent
                )
                uploadedMxc to eid
            }
            updateLocalMessage(roomId, localEventId) {
                it.copy(
                    eventId = eventId.ifBlank { localEventId },
                    mediaMxcUrl = mxcUrl,
                    deliveryStatus = DeliveryStatus.SENT
                )
            }
        } catch (e: Exception) {
            updateLocalMessage(roomId, localEventId) {
                it.copy(deliveryStatus = DeliveryStatus.FAILED)
            }
            throw e
        }
    }

    fun fileDownloadKey(message: TimelineMessage): String =
        message.mediaMxcUrl ?: message.localTxnId ?: message.eventId

    fun recordDownloadedFile(message: TimelineMessage, uriOrPath: String) {
        val key = fileDownloadKey(message)
        val next = _downloadedFiles.value + (key to uriOrPath)
        _downloadedFiles.value = next
        storage.saveDownloadedFilesMap(next)
    }

    fun removeDownloadedFile(message: TimelineMessage) {
        val key = fileDownloadKey(message)
        if (!_downloadedFiles.value.containsKey(key)) return
        val next = _downloadedFiles.value - key
        _downloadedFiles.value = next
        storage.saveDownloadedFilesMap(next)
    }

    fun buildExactFilename(message: TimelineMessage): String {
        val candidate = (message.mediaFilename?.takeIf { it.isNotBlank() }
            ?: message.body.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
            ?: "attachment")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .trim()
            .take(96)
        val hasExt = candidate.contains('.') && !candidate.endsWith('.')
        if (hasExt) return candidate
        val mime = message.mediaMimeType?.substringBefore(';')?.trim()
        val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?.takeIf { it.isNotBlank() }
        return if (ext != null) "$candidate.$ext" else candidate
    }

    suspend fun downloadMediaBytes(
        message: TimelineMessage,
        contentResolver: ContentResolver
    ): Result<Pair<String, ByteArray>> = runCatching {
        val exactName = buildExactFilename(message)

        // 1. Local file path (decrypted E2EE media or local copy)
        val localUriStr = message.localPreviewUri
        if (localUriStr != null && !localUriStr.startsWith("content://")) {
            val localFile = File(localUriStr.removePrefix("file://"))
            if (localFile.exists() && localFile.length() > 0) {
                return@runCatching exactName to localFile.readBytes()
            }
        }

        // 2. Content URI (file just picked on this device)
        if (localUriStr != null && localUriStr.startsWith("content://")) {
            val localBytes = runCatching {
                contentResolver.openInputStream(Uri.parse(localUriStr))?.use { it.readBytes() }
            }.getOrNull()
            if (localBytes != null && localBytes.isNotEmpty()) {
                return@runCatching exactName to localBytes
            }
        }

        // 3. Remote download (encrypted or unencrypted mxc://)
        val currentSession = _session.value ?: error("Not signed in")
        val encJsonStr = message.mediaEncryptedFileJson
        if (!encJsonStr.isNullOrBlank()) {
            val fileJson = JsonParser.parseString(encJsonStr).asJsonObject
            val encMxc = fileJson.get("url")?.asString ?: message.mediaMxcUrl ?: error("Missing media URL")
            val version = fileJson.get("v")?.asString
            val keyObj = fileJson.getAsJsonObject("key") ?: error("Missing attachment key object")
            val keyK = keyObj.get("k")?.asString ?: error("Missing attachment key")
            val alg = keyObj.get("alg")?.asString
            val kty = keyObj.get("kty")?.asString
            val iv = fileJson.get("iv")?.asString ?: error("Missing attachment IV")
            val sha = fileJson.getAsJsonObject("hashes")?.get("sha256")?.asString
            val encryptedBytes = api.downloadMxcBytes(currentSession, encMxc)
            val decrypted = AttachmentCrypto.decrypt(
                ciphertext = encryptedBytes,
                base64UrlKey = keyK,
                base64Iv = iv,
                expectedSha256Base64 = sha,
                version = version,
                algorithm = alg,
                keyType = kty
            )
            return@runCatching exactName to decrypted
        }

        val mxc = message.mediaMxcUrl ?: error("No media URL")
        val bytes = api.downloadMxcBytes(currentSession, mxc)
        exactName to bytes
    }

    suspend fun resolveFileForViewing(
        message: TimelineMessage,
        cacheDir: File,
        contentResolver: ContentResolver
    ): Result<File> = runCatching {
        val exactName = buildExactFilename(message)
        val safeSubdir = message.eventId.takeLast(12).replace(Regex("[^a-zA-Z0-9_]"), "").ifBlank { "file" }
        val outDir = File(File(cacheDir, "shared_files"), safeSubdir).apply { mkdirs() }
        val outFile = File(outDir, exactName)
        if (outFile.exists() && outFile.length() > 0) return@runCatching outFile

        val (_, bytes) = downloadMediaBytes(message, contentResolver).getOrThrow()
        outFile.writeBytes(bytes)
        outFile
    }

    suspend fun toggleReaction(roomId: String, message: TimelineMessage, emoji: String) {
        enqueueToggleReaction(roomId, message, emoji)
    }

    fun enqueueToggleReaction(roomId: String, message: TimelineMessage, emoji: String) {
        val currentSession = _session.value ?: return
        val myUserId = currentSession.userId
        val targetEventId = message.eventId
        val txnId = "secuex_react_${UUID.randomUUID()}"
        val localReactId = "local_react_$txnId"

        var removedRealEvents: List<RawReactionEvent> = emptyList()
        var didRemove = false

        // Apply locally synchronously on caller thread so UI updates on the very same frame
        _storeState.update { state ->
            val room = state.rooms[roomId] ?: return@update state
            val existingMine = room.rawReactions.values.filter {
                it.targetEventId == targetEventId && it.emoji == emoji && it.senderId == myUserId
            }
            val nextRaw = room.rawReactions.toMutableMap()
            val nextRedacted = room.redactedEventIds.toMutableSet()

            if (existingMine.isNotEmpty() || message.reactions.any { it.emoji == emoji && it.reactedByMe }) {
                didRemove = true
                removedRealEvents = existingMine.filter { !it.eventId.startsWith("local_react_") }
                existingMine.forEach { r ->
                    nextRaw.remove(r.eventId)
                    if (!r.eventId.startsWith("local_react_") && r.eventId != "demo_react") {
                        nextRedacted.add(r.eventId)
                    }
                }
            } else {
                didRemove = false
                nextRaw[localReactId] = RawReactionEvent(
                    eventId = if (currentSession.isDemo) "demo_react_${UUID.randomUUID()}" else localReactId,
                    targetEventId = targetEventId,
                    emoji = emoji,
                    senderId = myUserId
                )
            }

            val updatedMsgs = recomputeReactionsForTarget(
                messages = room.messages,
                targetEventId = targetEventId,
                rawReactions = nextRaw,
                myUserId = myUserId
            )
            state.copy(
                rooms = state.rooms + (
                    roomId to room.copy(
                        messages = updatedMsgs,
                        rawReactions = nextRaw,
                        redactedEventIds = nextRedacted
                    )
                )
            )
        }

        if (currentSession.isDemo) return

        scope.launch {
            if (didRemove) {
                val realToRedact = removedRealEvents
                if (realToRedact.isEmpty()) return@launch
                try {
                    for (ev in realToRedact) {
                        api.redactEvent(currentSession, roomId, ev.eventId, "secuex_react_${UUID.randomUUID()}")
                    }
                } catch (_: Exception) {
                    // Revert optimistic removal on failure
                    _storeState.update { state ->
                        val room = state.rooms[roomId] ?: return@update state
                        val nextRaw = room.rawReactions.toMutableMap()
                        val nextRedacted = room.redactedEventIds.toMutableSet()
                        realToRedact.forEach { ev ->
                            nextRaw[ev.eventId] = ev
                            nextRedacted.remove(ev.eventId)
                        }
                        val updatedMsgs = recomputeReactionsForTarget(
                            messages = room.messages,
                            targetEventId = targetEventId,
                            rawReactions = nextRaw,
                            myUserId = myUserId
                        )
                        state.copy(
                            rooms = state.rooms + (
                                roomId to room.copy(
                                    messages = updatedMsgs,
                                    rawReactions = nextRaw,
                                    redactedEventIds = nextRedacted
                                )
                            )
                        )
                    }
                }
            } else {
                try {
                    val realEventId = api.sendReaction(currentSession, roomId, txnId, targetEventId, emoji)
                    if (realEventId.isNotBlank()) {
                        _storeState.update { state ->
                            val room = state.rooms[roomId] ?: return@update state
                            val nextRaw = room.rawReactions.toMutableMap()
                            val stillPresent = nextRaw.containsKey(localReactId)
                            nextRaw.remove(localReactId)
                            if (stillPresent && realEventId !in room.redactedEventIds) {
                                nextRaw[realEventId] = RawReactionEvent(
                                    eventId = realEventId,
                                    targetEventId = targetEventId,
                                    emoji = emoji,
                                    senderId = myUserId
                                )
                            }
                            val updatedMsgs = recomputeReactionsForTarget(
                                messages = room.messages,
                                targetEventId = targetEventId,
                                rawReactions = nextRaw,
                                myUserId = myUserId
                            )
                            state.copy(
                                rooms = state.rooms + (
                                    roomId to room.copy(messages = updatedMsgs, rawReactions = nextRaw)
                                )
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Revert optimistic addition on failure
                    _storeState.update { state ->
                        val room = state.rooms[roomId] ?: return@update state
                        if (!room.rawReactions.containsKey(localReactId)) return@update state
                        val nextRaw = room.rawReactions - localReactId
                        val updatedMsgs = recomputeReactionsForTarget(
                            messages = room.messages,
                            targetEventId = targetEventId,
                            rawReactions = nextRaw,
                            myUserId = myUserId
                        )
                        state.copy(
                            rooms = state.rooms + (
                                roomId to room.copy(messages = updatedMsgs, rawReactions = nextRaw)
                            )
                        )
                    }
                }
            }
        }
    }

    private fun recomputeReactionsForTarget(
        messages: List<TimelineMessage>,
        targetEventId: String,
        rawReactions: Map<String, RawReactionEvent>,
        myUserId: String
    ): List<TimelineMessage> {
        val deduped = rawReactions.values
            .filter { it.targetEventId == targetEventId }
            .groupBy { it.emoji to it.senderId }
            .map { (_, items) ->
                items.firstOrNull { !it.eventId.startsWith("local_react_") } ?: items.first()
            }
        val grouped = deduped.groupBy { it.emoji }.map { (emoji, items) ->
            val mine = items.firstOrNull { it.senderId == myUserId }
            MessageReaction(
                emoji = emoji,
                count = items.size,
                reactedByMe = mine != null,
                myReactionEventId = mine?.eventId
            )
        }
        return messages.map { msg ->
            if (msg.eventId == targetEventId) msg.copy(reactions = grouped) else msg
        }
    }

    suspend fun sendTyping(roomId: String, typing: Boolean) {
        val currentSession = _session.value ?: return
        if (currentSession.isDemo) return
        runCatching { api.sendTyping(currentSession, roomId, typing) }
    }

    suspend fun markRoomAsRead(roomId: String) {
        val currentSession = _session.value ?: return
        val room = _storeState.value.rooms[roomId] ?: return
        val lastEvent = room.messages.lastOrNull() ?: return
        if (room.summary.unreadCount > 0 || room.summary.highlightCount > 0) {
            _storeState.update { state ->
                val target = state.rooms[roomId] ?: return@update state
                state.copy(
                    rooms = state.rooms + (
                        roomId to target.copy(
                            summary = target.summary.copy(unreadCount = 0, highlightCount = 0)
                        )
                    )
                )
            }
        }
        if (!currentSession.isDemo && !lastEvent.eventId.startsWith("local_")) {
            runCatching { api.sendReadReceipt(currentSession, roomId, lastEvent.eventId) }
        }
    }

    suspend fun loadOlderMessages(roomId: String): Result<Int> = runCatching {
        val currentSession = _session.value ?: return@runCatching 0
        if (currentSession.isDemo) return@runCatching 0
        val room = _storeState.value.rooms[roomId] ?: return@runCatching 0
        val token = room.summary.prevBatchToken ?: return@runCatching 0
        val (endToken, chunk) = api.fetchMessagesBackwards(currentSession, roomId, token, limit = 30)
        val existingMap = room.messages.associateBy { it.eventId }.toMutableMap()
        val missingKeys = mutableListOf<MissingRoomKey>()
        var addedCount = 0
        for (ev in chunk) {
            val rawType = ev.get("type")?.asString ?: continue
            val effectiveEv = if (rawType == "m.room.encrypted") {
                val dec = e2ee.tryDecryptRoomEvent(currentSession, roomId, ev)
                if (dec != null) {
                    e2ee.resolveDecryptedImageFileIfEncrypted(currentSession, dec)?.let { path ->
                        dec.addProperty("local_decrypted_path", path)
                    }
                    dec
                } else {
                    extractMissingKeyInfo(roomId, ev)?.let { missingKeys.add(it) }
                    ev
                }
            } else ev
            val type = effectiveEv.get("type")?.asString ?: continue
            if (type == "m.room.message" || type == "m.room.encrypted") {
                val parsed = MatrixSyncParser.parseTimelineMessageEvent(
                    roomId = roomId,
                    ev = effectiveEv,
                    members = room.members,
                    existingMessages = existingMap
                )
                if (parsed != null) {
                    val prev = existingMap[parsed.eventId]
                    if (prev == null || (prev.msgType == "m.encrypted" && parsed.msgType != "m.encrypted")) {
                        existingMap[parsed.eventId] = parsed
                        addedCount++
                    }
                }
            }
        }
        if (missingKeys.isNotEmpty()) {
            e2ee.requestMissingRoomKeys(currentSession, missingKeys)
        }
        val sorted = existingMap.values.sortedBy { it.timestamp }
        _storeState.update { state ->
            val currentRoom = state.rooms[roomId] ?: return@update state
            state.copy(
                rooms = state.rooms + (
                    roomId to currentRoom.copy(
                        summary = currentRoom.summary.copy(prevBatchToken = endToken),
                        messages = sorted
                    )
                )
            )
        }
        addedCount
    }

    suspend fun joinRoom(roomIdOrAlias: String): Result<String> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        if (currentSession.isDemo) {
            _storeState.update { state ->
                val invited = state.rooms[roomIdOrAlias]
                if (invited != null) {
                    val joined = invited.copy(
                        summary = invited.summary.copy(
                            membership = RoomMembership.JOIN,
                            lastMessagePreview = "You joined the room"
                        )
                    )
                    state.copy(rooms = state.rooms + (roomIdOrAlias to joined))
                } else {
                    val id = if (roomIdOrAlias.startsWith("!")) roomIdOrAlias else "!$roomIdOrAlias"
                    val created = RoomStateData(
                        summary = RoomSummary(
                            roomId = id,
                            name = roomIdOrAlias.removePrefix("#").substringBefore(':'),
                            canonicalAlias = roomIdOrAlias.takeIf { it.startsWith("#") },
                            lastMessagePreview = "Joined room",
                            lastEventTimestamp = System.currentTimeMillis(),
                            memberCount = 1
                        )
                    )
                    state.copy(rooms = state.rooms + (id to created))
                }
            }
            return@runCatching roomIdOrAlias
        }
        api.joinRoom(currentSession, roomIdOrAlias)
    }

    suspend fun createRoom(
        name: String?,
        topic: String?,
        isDirect: Boolean,
        inviteUserId: String?,
        enableEncryption: Boolean = isDirect
    ): Result<String> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val invites = listOfNotNull(inviteUserId?.trim()?.takeIf { it.isNotBlank() })
        val resolvedName = name?.takeIf { it.isNotBlank() }
            ?: invites.firstOrNull()?.substringBefore(':')?.removePrefix("@")
            ?: "New Chat"
        val optimisticMembers = buildMap {
            put(
                currentSession.userId,
                RoomMember(
                    userId = currentSession.userId,
                    displayName = currentSession.userId.substringBefore(':').removePrefix("@"),
                    membership = "join"
                )
            )
            invites.forEach { uid ->
                put(
                    uid,
                    RoomMember(
                        userId = uid,
                        displayName = uid.substringBefore(':').removePrefix("@"),
                        membership = "invite"
                    )
                )
            }
        }
        if (currentSession.isDemo) {
            val id = "!demo_${UUID.randomUUID().toString().take(8)}:matrix.org"
            val newRoom = RoomStateData(
                summary = RoomSummary(
                    roomId = id,
                    name = resolvedName,
                    topic = topic,
                    isDirect = isDirect,
                    isEncrypted = enableEncryption,
                    lastMessagePreview = "Conversation created",
                    lastEventTimestamp = System.currentTimeMillis(),
                    memberCount = optimisticMembers.size
                ),
                members = optimisticMembers
            )
            _storeState.update { it.copy(rooms = it.rooms + (id to newRoom)) }
            return@runCatching id
        }
        val realId = api.createRoom(currentSession, name, topic, isDirect, invites, enableEncryption)
        // Seed optimistic room immediately so sending the first message works & encrypts before next /sync
        _storeState.update { state ->
            if (state.rooms.containsKey(realId)) {
                state
            } else {
                val seeded = RoomStateData(
                    summary = RoomSummary(
                        roomId = realId,
                        name = resolvedName,
                        topic = topic,
                        isDirect = isDirect,
                        isEncrypted = enableEncryption,
                        lastEventTimestamp = System.currentTimeMillis(),
                        memberCount = optimisticMembers.size
                    ),
                    members = optimisticMembers
                )
                state.copy(rooms = state.rooms + (realId to seeded))
            }
        }
        realId
    }

    suspend fun enableRoomEncryption(roomId: String): Result<Unit> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        if (!currentSession.isDemo) {
            api.enableRoomEncryption(currentSession, roomId)
        }
        _storeState.update { state ->
            val existing = state.rooms[roomId] ?: return@update state
            state.copy(
                rooms = state.rooms + (
                    roomId to existing.copy(
                        summary = existing.summary.copy(isEncrypted = true)
                    )
                )
            )
        }
    }

    suspend fun leaveRoom(roomId: String): Result<Unit> = runCatching {
        val currentSession = _session.value ?: return@runCatching
        if (!currentSession.isDemo) {
            api.leaveRoom(currentSession, roomId)
        }
        _storeState.update { state ->
            state.copy(rooms = state.rooms - roomId)
        }
    }

    suspend fun updateMyAvatar(
        bytes: ByteArray,
        mimeType: String,
        filename: String
    ): Result<String> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val localPath = storage.saveLocalAvatarBytes(SELF_AVATAR_KEY, bytes)
        setLocalAvatarMapping(SELF_AVATAR_KEY, localPath)

        if (currentSession.isDemo) {
            return@runCatching "Profile avatar updated (demo)"
        }

        val mxcUrl = api.uploadMedia(currentSession, bytes, mimeType, filename)
        api.setAvatarUrl(currentSession, mxcUrl)
        val updated = currentSession.copy(avatarMxc = mxcUrl)
        _session.value = updated
        storage.saveSession(updated)
        "Profile avatar updated on Matrix"
    }

    suspend fun updateMyDisplayName(displayName: String): Result<String> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val clean = displayName.trim()
        require(clean.isNotBlank()) { "Display name cannot be empty" }
        if (!currentSession.isDemo) {
            api.setDisplayName(currentSession, clean)
        }
        val updated = currentSession.copy(displayName = clean)
        _session.value = updated
        storage.saveSession(updated)
        "Display name updated"
    }

    suspend fun updateRoomAvatar(
        roomId: String,
        bytes: ByteArray,
        mimeType: String,
        filename: String,
        localOnly: Boolean = false
    ): Result<String> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val localPath = storage.saveLocalAvatarBytes(roomId, bytes)

        if (localOnly || currentSession.isDemo) {
            setLocalAvatarMapping(roomId, localPath)
            return@runCatching "Local room avatar saved"
        }

        try {
            val mxcUrl = api.uploadMedia(currentSession, bytes, mimeType, filename)
            api.setRoomAvatar(currentSession, roomId, mxcUrl)
            // Update local summary immediately & clear local override since server now hosts it
            setLocalAvatarMapping(roomId, null)
            _storeState.update { state ->
                val target = state.rooms[roomId] ?: return@update state
                state.copy(
                    rooms = state.rooms + (
                        roomId to target.copy(summary = target.summary.copy(avatarMxc = mxcUrl))
                    )
                )
            }
            "Room avatar updated on server"
        } catch (e: MatrixApiException) {
            if (e.statusCode == 403 || e.errcode == "M_FORBIDDEN") {
                setLocalAvatarMapping(roomId, localPath)
                "No server permission — saved as local avatar"
            } else {
                throw e
            }
        }
    }

    fun clearLocalAvatar(key: String) {
        setLocalAvatarMapping(key, null)
    }

    private fun setLocalAvatarMapping(key: String, path: String?) {
        _localAvatars.update { current ->
            val next = if (path == null) current - key else current + (key to path)
            storage.saveLocalAvatarsMap(next)
            next
        }
    }

    suspend fun updateRoomName(
        roomId: String,
        newName: String,
        localOnly: Boolean
    ): Result<RoomRenameOutcome> = runCatching {
        val currentSession = _session.value ?: error("Not signed in")
        val clean = newName.trim()
        require(clean.isNotEmpty()) { "Room name cannot be empty" }

        if (localOnly) {
            setLocalRoomNameMapping(roomId, clean)
            return@runCatching RoomRenameOutcome.SAVED_LOCAL
        }

        if (currentSession.isDemo) {
            setLocalRoomNameMapping(roomId, null)
            _storeState.update { state ->
                val target = state.rooms[roomId] ?: return@update state
                state.copy(
                    rooms = state.rooms + (
                        roomId to target.copy(summary = target.summary.copy(name = clean))
                    )
                )
            }
            return@runCatching RoomRenameOutcome.SAVED_GLOBAL
        }

        try {
            api.setRoomName(currentSession, roomId, clean)
            setLocalRoomNameMapping(roomId, null)
            _storeState.update { state ->
                val target = state.rooms[roomId] ?: return@update state
                state.copy(
                    rooms = state.rooms + (
                        roomId to target.copy(summary = target.summary.copy(name = clean))
                    )
                )
            }
            RoomRenameOutcome.SAVED_GLOBAL
        } catch (e: MatrixApiException) {
            if (e.statusCode == 403 || e.errcode == "M_FORBIDDEN") {
                setLocalRoomNameMapping(roomId, clean)
                RoomRenameOutcome.SAVED_LOCAL_NO_PERMISSION
            } else {
                throw e
            }
        }
    }

    fun clearLocalRoomName(roomId: String) {
        setLocalRoomNameMapping(roomId, null)
    }

    private fun setLocalRoomNameMapping(roomId: String, name: String?) {
        _localRoomNames.update { current ->
            val next = if (name == null) current - roomId else current + (roomId to name)
            storage.saveLocalRoomNamesMap(next)
            next
        }
    }

    fun saveDraft(roomId: String, text: String) {
        if (roomId.isBlank()) return
        val normalized = if (text.isBlank()) null else text
        _roomDrafts.update { current ->
            val existing = current[roomId]
            if (existing == normalized) return@update current
            val next = if (normalized == null) current - roomId else current + (roomId to normalized)
            storage.saveRoomDraftsMap(next)
            next
        }
    }

    fun clearDraft(roomId: String) = saveDraft(roomId, "")

    suspend fun logout() {
        syncJob?.cancel()
        val currentSession = _session.value
        if (currentSession != null && !currentSession.isDemo) {
            runCatching { api.logout(currentSession) }
        }
        e2ee.onLogout(currentSession)
        storage.clearSession()
        _localAvatars.value = emptyMap()
        _localRoomNames.value = emptyMap()
        _roomDrafts.value = emptyMap()
        _session.value = null
        _storeState.value = MatrixStoreState()
        _syncStatus.value = SyncStatus.Idle
    }

    private fun emitIncomingNotifications(
        prevState: MatrixStoreState,
        nextState: MatrixStoreState,
        myUserId: String
    ) {
        for ((roomId, nextRoom) in nextState.rooms) {
            val prevRoom = prevState.rooms[roomId]
            if (nextRoom.summary.membership == RoomMembership.INVITE) {
                if (prevRoom?.summary?.membership != RoomMembership.INVITE) {
                    val inviteKey = "invite_$roomId"
                    if (markEventNotified(inviteKey)) {
                        _incomingEvents.tryEmit(
                            IncomingNotificationEvent.RoomInvite(
                                roomId = roomId,
                                roomName = _localRoomNames.value[roomId] ?: nextRoom.summary.name,
                                inviterId = nextRoom.summary.inviterId
                            )
                        )
                    }
                }
                continue
            }
            if (nextRoom.summary.membership != RoomMembership.JOIN) continue
            val prevEventIds = prevRoom?.messages?.mapTo(mutableSetOf()) { it.eventId }.orEmpty()
            val newMessages = nextRoom.messages.filter { msg ->
                msg.eventId !in prevEventIds &&
                    !msg.eventId.startsWith("local_") &&
                    msg.senderId != myUserId &&
                    msg.msgType != "m.redacted"
            }.takeLast(5)
            for (msg in newMessages) {
                if (markEventNotified(msg.eventId)) {
                    _incomingEvents.tryEmit(
                        IncomingNotificationEvent.NewMessage(
                            roomId = roomId,
                            roomName = _localRoomNames.value[roomId] ?: nextRoom.summary.name,
                            isDirect = nextRoom.summary.isDirect,
                            isEncrypted = nextRoom.summary.isEncrypted,
                            eventId = msg.eventId,
                            senderId = msg.senderId,
                            senderName = msg.senderName,
                            body = msg.body,
                            msgType = msg.msgType,
                            timestamp = msg.timestamp
                        )
                    )
                }
            }
        }
    }

    private fun markEventNotified(eventId: String): Boolean {
        synchronized(notifiedEventIds) {
            if (!notifiedEventIds.add(eventId)) return false
            while (notifiedEventIds.size > 250) {
                val it = notifiedEventIds.iterator()
                if (it.hasNext()) {
                    it.next()
                    it.remove()
                }
            }
            return true
        }
    }

    companion object {
        const val SELF_AVATAR_KEY = "__self__"
    }

    private fun appendOrReplaceLocalMessage(roomId: String, message: TimelineMessage) {
        _storeState.update { state ->
            val room = state.rooms[roomId] ?: return@update state
            val updatedMessages = room.messages + message
            val updatedSummary = room.summary.copy(
                lastMessagePreview = message.body,
                lastMessageSender = message.senderName,
                lastEventTimestamp = message.timestamp
            )
            state.copy(
                rooms = state.rooms + (
                    roomId to room.copy(summary = updatedSummary, messages = updatedMessages)
                )
            )
        }
    }

    private fun updateLocalMessage(
        roomId: String,
        targetEventId: String,
        transform: (TimelineMessage) -> TimelineMessage
    ) {
        _storeState.update { state ->
            val room = state.rooms[roomId] ?: return@update state
            val updatedMessages = room.messages.map {
                if (it.eventId == targetEventId) transform(it) else it
            }
            state.copy(rooms = state.rooms + (roomId to room.copy(messages = updatedMessages)))
        }
    }

    private fun simulateDemoReplyIfApplicable(roomId: String, userText: String) {
        if (roomId != "!dm_alice:matrix.org") return
        scope.launch {
            delay(1_100L)
            val reply = TimelineMessage(
                eventId = "\$demo_reply_${System.currentTimeMillis()}",
                roomId = roomId,
                senderId = "@alice:matrix.org",
                senderName = "Alice",
                timestamp = System.currentTimeMillis(),
                body = "Got it: \"$userText\" — love the spring motion!"
            )
            appendOrReplaceLocalMessage(roomId, reply)
        }
    }
}
