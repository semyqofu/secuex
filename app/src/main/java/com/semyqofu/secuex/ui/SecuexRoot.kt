package com.semyqofu.secuex.ui

import android.Manifest
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.toShape
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.semyqofu.secuex.MainViewModel
import com.semyqofu.secuex.R
import com.semyqofu.secuex.resolveAppLocale
import com.semyqofu.secuex.service.SecuexNotificationHelper
import com.semyqofu.secuex.ui.components.AsrLanguagePacksBottomSheet
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.haptics.rememberSecuexHaptics
import java.util.Locale
import com.semyqofu.secuex.ui.screens.ChatTimelineScreen
import com.semyqofu.secuex.ui.screens.LoginScreen
import com.semyqofu.secuex.ui.screens.NewChatBottomSheet
import com.semyqofu.secuex.ui.screens.RoomDetailsBottomSheet
import com.semyqofu.secuex.ui.screens.RoomListScreen
import com.semyqofu.secuex.ui.screens.SettingsScreen
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import com.semyqofu.secuex.ui.theme.SecuexTheme

private enum class AppDestination {
    ROOMS,
    TIMELINE,
    SETTINGS
}

@Composable
fun SecuexRoot(
    viewModel: MainViewModel,
    windowSizeClass: WindowSizeClass
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loginState by viewModel.loginState.collectAsStateWithLifecycle()
    val asrModelState by viewModel.asrModelState.collectAsStateWithLifecycle()
    val voiceTranscripts by viewModel.voiceTranscripts.collectAsStateWithLifecycle()
    val showAsrPacksSheet by viewModel.showAsrPacksSheet.collectAsStateWithLifecycle()
    val asrSheetPromptMissing by viewModel.asrSheetPromptMissing.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showRoomDetailsSheet by remember { mutableStateOf(false) }
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current

    val targetLocale = remember(uiState.preferences.languageTag) {
        resolveAppLocale(uiState.preferences.languageTag).also {
            Locale.setDefault(it)
        }
    }
    val localizedConfig = remember(baseConfig, targetLocale) {
        Configuration(baseConfig).apply {
            setLocale(targetLocale)
        }
    }
    val localizedResources = remember(baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig).resources
    }
    val context = remember(baseContext, localizedResources) {
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedResources
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var promptedNotifPermission by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(uiState.session?.userId, uiState.preferences.notificationsEnabled) {
        val activeSession = uiState.session
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            activeSession != null &&
            !activeSession.isDemo &&
            uiState.preferences.notificationsEnabled &&
            !promptedNotifPermission &&
            !SecuexNotificationHelper.hasNotificationPermission(baseContext)
        ) {
            promptedNotifPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isExpanded = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val haptics = rememberSecuexHaptics(
        enabled = uiState.preferences.hapticsEnabled,
        strength = uiState.preferences.hapticStrength
    )

    CompositionLocalProvider(
        LocalContext provides context,
        LocalConfiguration provides localizedConfig,
        LocalResources provides localizedResources,
        LocalSecuexHaptics provides haptics
    ) {
    SecuexTheme(
        themeMode = uiState.preferences.themeMode,
        dynamicColor = uiState.preferences.dynamicColor,
        accentPreset = uiState.preferences.accentPreset
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.surface
        ) { _ ->
            val session = uiState.session
            if (session == null) {
                showSettings = false
                LoginScreen(
                    state = loginState,
                    onAuthModeChanged = viewModel::onAuthModeChanged,
                    onServerChanged = viewModel::onServerInputChanged,
                    onUsernameChanged = viewModel::onUsernameChanged,
                    onPasswordChanged = viewModel::onPasswordChanged,
                    onConfirmPasswordChanged = viewModel::onConfirmPasswordChanged,
                    onRegistrationTokenChanged = viewModel::onRegistrationTokenChanged,
                    onProbeServer = viewModel::probeHomeserver,
                    onSignIn = viewModel::signIn,
                    onRegister = viewModel::registerAccount,
                    onPrepareSsoUrl = viewModel::prepareSsoUrl,
                    onDemoMode = viewModel::startDemoMode,
                    scrollHapticsEnabled = uiState.preferences.scrollHapticsEnabled,
                    scrollHapticStepDp = uiState.preferences.scrollHapticStepDp
                )
            } else {
                val activeRoom = uiState.activeRoom

                if (isExpanded) {
                    // Adaptive Two-Pane List-Detail layout for Tablets / Foldables
                    BackHandler(enabled = showSettings) {
                        showSettings = false
                    }
                    if (showSettings) {
                        SettingsScreen(
                            state = uiState,
                            onBack = { showSettings = false },
                            onChangeAvatar = viewModel::updateMyAvatar,
                            onChangeDisplayName = viewModel::updateMyDisplayName,
                            onThemeModeChange = viewModel::setThemeMode,
                            onDynamicColorChange = viewModel::setDynamicColor,
                            onAccentPresetChange = viewModel::setAccentPreset,
                            onLanguageChange = viewModel::setLanguageTag,
                            onQuickReactionsChange = viewModel::setQuickReactions,
                            onResetQuickReactions = viewModel::resetQuickReactions,
                            onDoubleTapReactionChange = viewModel::setDoubleTapReaction,
                            onToggleFilterVisibility = viewModel::toggleFilterVisibility,
                            onSaveFolder = viewModel::upsertCustomFolder,
                            onDeleteFolder = viewModel::deleteCustomFolder,
                            onNotificationsEnabledChange = viewModel::setNotificationsEnabled,
                            onKeepOnlineChange = viewModel::setKeepOnlineInBackground,
                            onHapticsEnabledChange = viewModel::setHapticsEnabled,
                            onScrollHapticsEnabledChange = viewModel::setScrollHapticsEnabled,
                            onScrollHapticStepDpChange = viewModel::setScrollHapticStepDp,
                            onHapticStrengthChange = viewModel::setHapticStrength,
                            asrModelState = asrModelState,
                            isAsrNativeAvailable = viewModel.isAsrNativeAvailable,
                            onOpenAsrPacks = { viewModel.openAsrPacksSheet(promptMissing = false) },
                            onAsrPreferredLanguageChange = viewModel::setAsrPreferredLanguage,
                            onAsrAutoDetectChange = viewModel::setAsrAutoDetect,
                            onAsrParagraphsChange = viewModel::setAsrParagraphFormatting,
                            onAsrBeamSizeChange = viewModel::setAsrBeamSize,
                            onRepublishE2eeKeys = viewModel::republishE2eeKeys,
                            onRetrySync = viewModel::retrySync,
                            onSignOut = viewModel::signOut
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            RoomListScreen(
                                state = uiState,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectFolder = viewModel::selectFolder,
                                onOpenRoom = viewModel::openRoom,
                                onAcceptInvite = viewModel::joinRoom,
                                onDeclineInvite = viewModel::leaveRoom,
                                onOpenSettings = { showSettings = true },
                                onOpenNewChat = { showNewChatSheet = true },
                                onRetrySync = viewModel::retrySync,
                                modifier = Modifier
                                    .width(360.dp)
                                    .fillMaxHeight()
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                if (activeRoom != null) {
                                    ChatTimelineScreen(
                                        roomData = activeRoom,
                                        myUserId = session.userId,
                                        homeserverUrl = session.homeserverUrl,
                                        localRoomAvatarPath = uiState.localAvatars[activeRoom.summary.roomId],
                                        savedDraft = uiState.roomDrafts[activeRoom.summary.roomId].orEmpty(),
                                        downloadedFileKeys = uiState.downloadedFiles.keys,
                                        quickReactions = uiState.preferences.quickReactions,
                                        doubleTapReaction = uiState.preferences.doubleTapReaction,
                                        scrollHapticsEnabled = uiState.preferences.scrollHapticsEnabled,
                                        scrollHapticStepDp = uiState.preferences.scrollHapticStepDp,
                                        replyingTo = uiState.replyingTo,
                                        editingMessage = uiState.editingMessage,
                                        isLoadingOlder = uiState.isLoadingOlder,
                                        isUploadingMedia = uiState.isUploadingMedia,
                                        showBackButton = false,
                                        onBack = {},
                                        onOpenRoomInfo = { showRoomDetailsSheet = true },
                                        onSendMessage = viewModel::sendMessage,
                                        onRetryMessage = viewModel::retryMessage,
                                        onComposerTextChanged = viewModel::onComposerTextChanged,
                                        onSetReply = viewModel::setReplyingTo,
                                        onSetEditing = viewModel::setEditingMessage,
                                        onEditMessage = viewModel::submitEdit,
                                        onDeleteMessage = viewModel::deleteMessage,
                                        onToggleReaction = viewModel::toggleReaction,
                                        onPickImage = viewModel::uploadAndSendImage,
                                        onPickFile = viewModel::uploadAndSendFile,
                                        onSendVoice = viewModel::sendVoiceRecording,
                                        onResolveAudioFile = { msg -> viewModel.resolveAudioFileForPlayback(msg, context) },
                                        voiceTranscripts = voiceTranscripts,
                                        onTranscribeVoice = { msg, retry -> viewModel.transcribeVoiceMessage(msg, context, retry) },
                                        onClearTranscript = viewModel::clearVoiceTranscript,
                                        onDownloadFile = { msg -> viewModel.downloadFileToDownloads(msg, context, openIfAlreadyDownloaded = true) },
                                        onForceSaveFile = { msg -> viewModel.downloadFileToDownloads(msg, context, openIfAlreadyDownloaded = false) },
                                        onOpenFile = { msg -> viewModel.openMediaAttachment(msg, context) },
                                        onLoadOlder = viewModel::loadOlderMessages,
                                        onFeedbackMessage = viewModel::showMessage
                                    )
                                } else {
                                    EmptyDetailPane()
                                }
                            }
                        }
                    }
                } else {
                    // Compact Screen Single-Pane with Expressive Spring Transitions
                    val currentDestination = when {
                        showSettings -> AppDestination.SETTINGS
                        activeRoom != null -> AppDestination.TIMELINE
                        else -> AppDestination.ROOMS
                    }

                    BackHandler(enabled = currentDestination != AppDestination.ROOMS) {
                        when (currentDestination) {
                            AppDestination.SETTINGS -> showSettings = false
                            AppDestination.TIMELINE -> viewModel.openRoom(null)
                            AppDestination.ROOMS -> Unit
                        }
                    }

                    AnimatedContent(
                        targetState = currentDestination,
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val animSpec = spring<androidx.compose.ui.unit.IntOffset>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                            if (forward) {
                                (slideInHorizontally(animSpec) { it / 4 } + fadeIn()) togetherWith
                                    (slideOutHorizontally(animSpec) { -it / 6 } + fadeOut())
                            } else {
                                (slideInHorizontally(animSpec) { -it / 4 } + fadeIn()) togetherWith
                                    (slideOutHorizontally(animSpec) { it / 6 } + fadeOut())
                            }
                        },
                        label = "compactNav"
                    ) { dest ->
                        when (dest) {
                            AppDestination.ROOMS -> {
                                RoomListScreen(
                                    state = uiState,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectFilter = viewModel::selectFilter,
                                    onSelectFolder = viewModel::selectFolder,
                                    onOpenRoom = viewModel::openRoom,
                                    onAcceptInvite = viewModel::joinRoom,
                                    onDeclineInvite = viewModel::leaveRoom,
                                    onOpenSettings = { showSettings = true },
                                    onOpenNewChat = { showNewChatSheet = true },
                                    onRetrySync = viewModel::retrySync
                                )
                            }
                            AppDestination.TIMELINE -> {
                                activeRoom?.let { room ->
                                    ChatTimelineScreen(
                                        roomData = room,
                                        myUserId = session.userId,
                                        homeserverUrl = session.homeserverUrl,
                                        localRoomAvatarPath = uiState.localAvatars[room.summary.roomId],
                                        savedDraft = uiState.roomDrafts[room.summary.roomId].orEmpty(),
                                        downloadedFileKeys = uiState.downloadedFiles.keys,
                                        quickReactions = uiState.preferences.quickReactions,
                                        doubleTapReaction = uiState.preferences.doubleTapReaction,
                                        scrollHapticsEnabled = uiState.preferences.scrollHapticsEnabled,
                                        scrollHapticStepDp = uiState.preferences.scrollHapticStepDp,
                                        replyingTo = uiState.replyingTo,
                                        editingMessage = uiState.editingMessage,
                                        isLoadingOlder = uiState.isLoadingOlder,
                                        isUploadingMedia = uiState.isUploadingMedia,
                                        showBackButton = true,
                                        onBack = { viewModel.openRoom(null) },
                                        onOpenRoomInfo = { showRoomDetailsSheet = true },
                                        onSendMessage = viewModel::sendMessage,
                                        onRetryMessage = viewModel::retryMessage,
                                        onComposerTextChanged = viewModel::onComposerTextChanged,
                                        onSetReply = viewModel::setReplyingTo,
                                        onSetEditing = viewModel::setEditingMessage,
                                        onEditMessage = viewModel::submitEdit,
                                        onDeleteMessage = viewModel::deleteMessage,
                                        onToggleReaction = viewModel::toggleReaction,
                                        onPickImage = viewModel::uploadAndSendImage,
                                        onPickFile = viewModel::uploadAndSendFile,
                                        onSendVoice = viewModel::sendVoiceRecording,
                                        onResolveAudioFile = { msg -> viewModel.resolveAudioFileForPlayback(msg, context) },
                                        voiceTranscripts = voiceTranscripts,
                                        onTranscribeVoice = { msg, retry -> viewModel.transcribeVoiceMessage(msg, context, retry) },
                                        onClearTranscript = viewModel::clearVoiceTranscript,
                                        onDownloadFile = { msg -> viewModel.downloadFileToDownloads(msg, context, openIfAlreadyDownloaded = true) },
                                        onForceSaveFile = { msg -> viewModel.downloadFileToDownloads(msg, context, openIfAlreadyDownloaded = false) },
                                        onOpenFile = { msg -> viewModel.openMediaAttachment(msg, context) },
                                        onLoadOlder = viewModel::loadOlderMessages,
                                        onFeedbackMessage = viewModel::showMessage
                                    )
                                }
                            }
                            AppDestination.SETTINGS -> {
                                SettingsScreen(
                                    state = uiState,
                                    onBack = { showSettings = false },
                                    onChangeAvatar = viewModel::updateMyAvatar,
                                    onChangeDisplayName = viewModel::updateMyDisplayName,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onDynamicColorChange = viewModel::setDynamicColor,
                                    onAccentPresetChange = viewModel::setAccentPreset,
                                    onLanguageChange = viewModel::setLanguageTag,
                                    onQuickReactionsChange = viewModel::setQuickReactions,
                                    onResetQuickReactions = viewModel::resetQuickReactions,
                                    onDoubleTapReactionChange = viewModel::setDoubleTapReaction,
                                    onToggleFilterVisibility = viewModel::toggleFilterVisibility,
                                    onSaveFolder = viewModel::upsertCustomFolder,
                                    onDeleteFolder = viewModel::deleteCustomFolder,
                                    onNotificationsEnabledChange = viewModel::setNotificationsEnabled,
                                    onKeepOnlineChange = viewModel::setKeepOnlineInBackground,
                                    onHapticsEnabledChange = viewModel::setHapticsEnabled,
                                    onScrollHapticsEnabledChange = viewModel::setScrollHapticsEnabled,
                                    onScrollHapticStepDpChange = viewModel::setScrollHapticStepDp,
                                    onHapticStrengthChange = viewModel::setHapticStrength,
                                    asrModelState = asrModelState,
                                    isAsrNativeAvailable = viewModel.isAsrNativeAvailable,
                                    onOpenAsrPacks = { viewModel.openAsrPacksSheet(promptMissing = false) },
                                    onAsrPreferredLanguageChange = viewModel::setAsrPreferredLanguage,
                                    onAsrAutoDetectChange = viewModel::setAsrAutoDetect,
                                    onAsrParagraphsChange = viewModel::setAsrParagraphFormatting,
                                    onAsrBeamSizeChange = viewModel::setAsrBeamSize,
                                    onRepublishE2eeKeys = viewModel::republishE2eeKeys,
                                    onRetrySync = viewModel::retrySync,
                                    onSignOut = viewModel::signOut
                                )
                            }
                        }
                    }
                }

                if (showNewChatSheet) {
                    NewChatBottomSheet(
                        onDismiss = { showNewChatSheet = false },
                        onCreateRoom = viewModel::createRoom,
                        onJoinRoom = viewModel::joinRoom
                    )
                }

                if (showRoomDetailsSheet && activeRoom != null) {
                    val roomId = activeRoom.summary.roomId
                    RoomDetailsBottomSheet(
                        roomData = activeRoom,
                        homeserverUrl = session.homeserverUrl,
                        localRoomAvatarPath = uiState.localAvatars[roomId],
                        localRoomName = uiState.localRoomNames[roomId],
                        onChangeRoomAvatar = { uri, localOnly ->
                            viewModel.updateRoomAvatar(roomId, uri, localOnly)
                        },
                        onClearLocalRoomAvatar = {
                            viewModel.clearLocalRoomAvatar(roomId)
                        },
                        onRenameRoom = { newName, localOnly ->
                            viewModel.updateRoomName(roomId, newName, localOnly)
                        },
                        onClearLocalRoomName = {
                            viewModel.clearLocalRoomName(roomId)
                        },
                        onEnableEncryption = {
                            viewModel.enableRoomEncryption(roomId)
                        },
                        onDismiss = { showRoomDetailsSheet = false },
                        onLeaveRoom = { viewModel.leaveRoom(roomId) }
                    )
                }

                if (showAsrPacksSheet) {
                    AsrLanguagePacksBottomSheet(
                        modelState = asrModelState,
                        isNativeAvailable = viewModel.isAsrNativeAvailable,
                        promptMissing = asrSheetPromptMissing,
                        currentLocale = targetLocale,
                        onDownloadPack = viewModel::downloadAsrPack,
                        onCancelDownload = viewModel::cancelAsrDownload,
                        onDeletePack = viewModel::deleteAsrPack,
                        onDownloadHelper = viewModel::downloadAsrHelper,
                        onDeleteHelper = viewModel::deleteAsrHelper,
                        onDismissError = { viewModel.clearAsrError() },
                        onDismiss = viewModel::dismissAsrPacksSheet
                    )
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyDetailPane() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(SecuexSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.empty_detail_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_detail_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
