package com.semyqofu.secuex.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.semyqofu.secuex.R
import com.semyqofu.secuex.VoiceTranscriptUiState
import com.semyqofu.secuex.asr.languageDisplayName
import com.semyqofu.secuex.matrix.DEFAULT_DOUBLE_TAP_REACTION
import com.semyqofu.secuex.matrix.DEFAULT_QUICK_REACTIONS
import com.semyqofu.secuex.matrix.DEFAULT_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.DeliveryStatus
import com.semyqofu.secuex.matrix.MAX_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MIN_SCROLL_HAPTIC_STEP_DP
import androidx.compose.ui.draw.rotate
import com.semyqofu.secuex.ui.components.ReactionEmojiPickerPanel
import com.semyqofu.secuex.matrix.MessageReaction
import com.semyqofu.secuex.matrix.MxcUrlResolver
import com.semyqofu.secuex.matrix.RoomStateData
import com.semyqofu.secuex.matrix.TimelineMessage
import com.semyqofu.secuex.ui.audio.VoiceAudioPlayer
import com.semyqofu.secuex.ui.audio.VoicePlaybackState
import com.semyqofu.secuex.ui.audio.VoiceRecorder
import com.semyqofu.secuex.ui.audio.VoiceRecordingResult
import com.semyqofu.secuex.ui.audio.formatVoiceDuration
import com.semyqofu.secuex.ui.audio.normalizeWaveformForDisplay
import com.semyqofu.secuex.ui.components.AvatarShapeKind
import com.semyqofu.secuex.ui.components.ExpressiveMediaViewer
import com.semyqofu.secuex.ui.components.MediaGalleryItem
import com.semyqofu.secuex.ui.components.SecuexAvatar
import com.semyqofu.secuex.ui.components.formatDateDivider
import com.semyqofu.secuex.ui.components.formatMessageTime
import com.semyqofu.secuex.ui.components.senderAccentColor
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.haptics.rememberScrollHapticConnection
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChatTimelineScreen(
    roomData: RoomStateData,
    myUserId: String,
    homeserverUrl: String,
    localRoomAvatarPath: String? = null,
    savedDraft: String = "",
    downloadedFileKeys: Set<String> = emptySet(),
    quickReactions: List<String> = DEFAULT_QUICK_REACTIONS,
    doubleTapReaction: String = DEFAULT_DOUBLE_TAP_REACTION,
    scrollHapticsEnabled: Boolean = true,
    scrollHapticStepDp: Int = DEFAULT_SCROLL_HAPTIC_STEP_DP,
    replyingTo: TimelineMessage?,
    editingMessage: TimelineMessage? = null,
    isLoadingOlder: Boolean,
    isUploadingMedia: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenRoomInfo: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetryMessage: (TimelineMessage) -> Unit,
    onComposerTextChanged: (String) -> Unit,
    onSetReply: (TimelineMessage?) -> Unit,
    onSetEditing: (TimelineMessage?) -> Unit = {},
    onEditMessage: (TimelineMessage, String) -> Unit = { _, _ -> },
    onDeleteMessage: (TimelineMessage) -> Unit = {},
    onToggleReaction: (TimelineMessage, String) -> Unit,
    onPickImage: (Uri, String?) -> Unit,
    onPickFile: (Uri, String?) -> Unit = { _, _ -> },
    onSendVoice: (VoiceRecordingResult) -> Unit = {},
    onResolveAudioFile: suspend (TimelineMessage) -> File? = { null },
    voiceTranscripts: Map<String, VoiceTranscriptUiState> = emptyMap(),
    onTranscribeVoice: (TimelineMessage, Boolean) -> Unit = { _, _ -> },
    onClearTranscript: (String) -> Unit = {},
    onDownloadFile: (TimelineMessage) -> Unit = {},
    onForceSaveFile: (TimelineMessage) -> Unit = onDownloadFile,
    onOpenFile: (TimelineMessage) -> Unit = {},
    onLoadOlder: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalSecuexHaptics.current
    val scrollDensity = LocalDensity.current
    val scrollHapticConnection = rememberScrollHapticConnection(
        enabled = scrollHapticsEnabled,
        stepDp = scrollHapticStepDp
    )
    var draft by remember(roomData.summary.roomId) { mutableStateOf(savedDraft) }
    var pendingAttachment by remember(roomData.summary.roomId) { mutableStateOf<PendingComposerAttachment?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var actionTargetMessage by remember { mutableStateOf<TimelineMessage?>(null) }
    var selectedGalleryEventId by remember { mutableStateOf<String?>(null) }
    var bottomDockHeightPx by remember { mutableStateOf(0) }

    LaunchedEffect(editingMessage?.eventId) {
        if (editingMessage != null) {
            draft = editingMessage.body
            pendingAttachment = null
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val meta = readUriMetadata(context, uri)
            pendingAttachment = PendingComposerAttachment(
                uri = uri,
                isPhoto = true,
                name = meta.first ?: context.getString(R.string.timeline_photo_attachment),
                sizeBytes = meta.second
            )
        }
    }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val meta = readUriMetadata(context, uri)
            pendingAttachment = PendingComposerAttachment(
                uri = uri,
                isPhoto = false,
                name = meta.first ?: context.getString(R.string.timeline_file_attachment),
                sizeBytes = meta.second
            )
        }
    }

    val summary = roomData.summary
    val reversedMessages = remember(roomData.messages) { roomData.messages.asReversed() }
    val galleryItems = remember(roomData.messages, homeserverUrl) {
        roomData.messages.mapNotNull { msg ->
            if (msg.msgType != "m.image") return@mapNotNull null
            val model: Any = MxcUrlResolver.toDownloadUrl(msg.mediaMxcUrl, homeserverUrl)
                ?: msg.localPreviewUri
                ?: return@mapNotNull null
            MediaGalleryItem(
                id = msg.localTxnId ?: msg.eventId,
                model = model,
                title = msg.body,
                senderName = msg.senderName,
                timestamp = msg.timestamp
            )
        }
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val voiceRecorder = remember(context) { VoiceRecorder(context) }
    val voicePlayer = remember(coroutineScope) { VoiceAudioPlayer(coroutineScope) }
    val voicePlaybackState by voicePlayer.state.collectAsState()
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingElapsedMs by remember { mutableStateOf(0L) }
    val liveAmplitudes = remember { mutableStateListOf<Float>() }

    DisposableEffect(roomData.summary.roomId) {
        onDispose {
            voiceRecorder.cancel()
            voicePlayer.release()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            liveAmplitudes.clear()
            while (isRecordingVoice) {
                recordingElapsedMs = voiceRecorder.elapsedMs()
                val amp = voiceRecorder.sampleAmplitude()
                liveAmplitudes.add(amp)
                if (liveAmplitudes.size > 24) {
                    liveAmplitudes.removeAt(0)
                }
                delay(80L)
            }
        }
    }

    val startVoiceRecording: () -> Unit = {
        showAttachMenu = false
        voicePlayer.stop()
        voiceRecorder.start()
            .onSuccess {
                haptics.attachToggle(opening = true)
                recordingElapsedMs = 0L
                isRecordingVoice = true
            }
            .onFailure {
                haptics.error()
                onFeedbackMessage(context.getString(R.string.voice_record_failed))
            }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            onFeedbackMessage(context.getString(R.string.voice_permission_required))
        }
    }

    BackHandler(enabled = isRecordingVoice) {
        voiceRecorder.cancel()
        isRecordingVoice = false
        haptics.tick()
    }

    val handleVoicePlayPause: (TimelineMessage) -> Unit = { msg ->
        val key = msg.localTxnId ?: msg.eventId
        val curr = voicePlaybackState
        if (curr.activeEventId == key) {
            haptics.tick()
            coroutineScope.launch {
                val resolved = onResolveAudioFile(msg)
                if (resolved != null) {
                    voicePlayer.togglePlayPause(key, resolved)
                }
            }
        } else {
            haptics.click()
            voicePlayer.setLoading(key)
            coroutineScope.launch {
                val resolved = onResolveAudioFile(msg)
                if (resolved != null) {
                    voicePlayer.togglePlayPause(key, resolved)
                } else {
                    voicePlayer.setLoading(null)
                    haptics.error()
                    onFeedbackMessage(context.getString(R.string.voice_play_failed))
                }
            }
        }
    }

    val showScrollToBottom by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
    }

    val topMessageKey = reversedMessages.firstOrNull()?.let { it.localTxnId ?: it.eventId }
    LaunchedEffect(topMessageKey) {
        if (topMessageKey != null && listState.firstVisibleItemIndex <= 1) {
            listState.animateScrollToItem(0)
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .imePadding()
            .nestedScroll(scrollHapticConnection)
    ) {
        val measuredBottomDockDp = with(scrollDensity) { bottomDockHeightPx.toDp() }
        val timelineBottomPadding = maxOf(
            navBarBottom + 96.dp,
            navBarBottom + SecuexSpacing.sm + measuredBottomDockDp + 10.dp
        )
        // Edge-to-edge Timeline scrolling underneath both floating pills
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            reverseLayout = true,
            contentPadding = PaddingValues(
                start = SecuexSpacing.md,
                end = SecuexSpacing.md,
                top = statusBarTop + 88.dp,
                bottom = timelineBottomPadding
            )
        ) {
            itemsIndexed(
                items = reversedMessages,
                key = { _, item -> item.localTxnId ?: item.eventId }
            ) { index, msg ->
                val newerMsg = if (index > 0) reversedMessages[index - 1] else null
                val olderMsg = if (index < reversedMessages.lastIndex) reversedMessages[index + 1] else null

                val groupedWithOlder = olderMsg != null &&
                    olderMsg.senderId == msg.senderId &&
                    (msg.timestamp - olderMsg.timestamp) < 180_000L &&
                    isSameDay(olderMsg.timestamp, msg.timestamp)

                val groupedWithNewer = newerMsg != null &&
                    newerMsg.senderId == msg.senderId &&
                    (newerMsg.timestamp - msg.timestamp) < 180_000L &&
                    isSameDay(newerMsg.timestamp, msg.timestamp)

                val showDateHeader = olderMsg == null || !isSameDay(olderMsg.timestamp, msg.timestamp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            fadeOutSpec = spring(stiffness = Spring.StiffnessMedium)
                        )
                        .padding(top = if (groupedWithOlder) 2.dp else 10.dp)
                ) {
                    if (showDateHeader) {
                        DateDividerPill(
                            label = formatDateDivider(msg.timestamp),
                            modifier = Modifier.padding(vertical = SecuexSpacing.xs)
                        )
                    }

                    val fileKey = msg.mediaMxcUrl ?: msg.localTxnId ?: msg.eventId
                    MessageBubbleRow(
                        message = msg,
                        isMine = msg.senderId == myUserId,
                        isDirectRoom = summary.isDirect,
                        homeserverUrl = homeserverUrl,
                        isFileDownloaded = fileKey in downloadedFileKeys,
                        showSenderName = !summary.isDirect && msg.senderId != myUserId && !groupedWithOlder,
                        showAvatar = !summary.isDirect && msg.senderId != myUserId && !groupedWithNewer,
                        groupedTop = groupedWithOlder,
                        groupedBottom = groupedWithNewer,
                        onLongClick = {
                            haptics.longPress()
                            actionTargetMessage = msg
                        },
                        onDoubleTap = {
                            if (msg.msgType != "m.redacted") {
                                haptics.reaction()
                                onToggleReaction(msg, doubleTapReaction)
                            }
                        },
                        onSwipeReply = { onSetReply(msg) },
                        onReactionTap = { emoji ->
                            haptics.reaction()
                            onToggleReaction(msg, emoji)
                        },
                        onRetry = { onRetryMessage(msg) },
                        onImageClick = {
                            selectedGalleryEventId = msg.localTxnId ?: msg.eventId
                        },
                        onFileClick = { onDownloadFile(msg) },
                        voicePlaybackState = voicePlaybackState,
                        onVoicePlayPause = { handleVoicePlayPause(msg) },
                        onVoiceSeek = { fraction ->
                            voicePlayer.seekTo(msg.localTxnId ?: msg.eventId, fraction)
                        },
                        onVoiceCycleSpeed = {
                            haptics.tick()
                            voicePlayer.cycleSpeed()
                        },
                        voiceTranscriptState = voiceTranscripts[msg.eventId],
                        onTranscribeVoice = { forceRetry ->
                            haptics.click()
                            onTranscribeVoice(msg, forceRetry)
                        },
                        onCopyTranscript = { text ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Transcript", text))
                            onFeedbackMessage(context.getString(R.string.timeline_copied))
                        },
                        onClearTranscript = {
                            haptics.tick()
                            onClearTranscript(msg.eventId)
                        }
                    )
                }
            }

            if (summary.prevBatchToken != null) {
                item(key = "load_older") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = SecuexSpacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoadingOlder) {
                            LinearWavyProgressIndicator(modifier = Modifier.width(160.dp))
                        } else {
                            FilledTonalButton(onClick = {
                                haptics.click()
                                onLoadOlder()
                            }) {
                                Text(stringResource(R.string.timeline_load_older))
                            }
                        }
                    }
                }
            }
        }

        // Top & Bottom gradient edge scrims so scrolling messages fade cleanly before system bars
        val surfaceColor = MaterialTheme.colorScheme.surface
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(statusBarTop + 66.dp)
                .background(
                    Brush.verticalGradient(
                        0f to surfaceColor,
                        0.45f to surfaceColor,
                        0.8f to surfaceColor.copy(alpha = 0.7f),
                        1f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(navBarBottom + 58.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.32f to surfaceColor.copy(alpha = 0.72f),
                        0.65f to surfaceColor,
                        1f to surfaceColor
                    )
                )
        )

        // Expressive Floating Top Pill Header
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (showBackButton) 6.dp else 10.dp,
                            end = 6.dp,
                            top = 6.dp,
                            bottom = 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                ) {
                    if (showBackButton) {
                        IconButton(onClick = {
                            haptics.tick()
                            onBack()
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                haptics.click()
                                onOpenRoomInfo()
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        SecuexAvatar(
                            name = summary.name,
                            seedKey = summary.roomId,
                            mxcUrl = summary.avatarMxc,
                            homeserverUrl = homeserverUrl,
                            localAvatarPath = localRoomAvatarPath,
                            size = 42.dp,
                            shapeKind = if (summary.isDirect) AvatarShapeKind.CIRCLE else AvatarShapeKind.SQUIRCLE,
                            showEncryptedBadge = summary.isEncrypted
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when {
                                summary.typingUserIds.isNotEmpty() -> {
                                    val names = summary.typingUserIds.map { uid ->
                                        roomData.members[uid]?.displayName ?: uid.substringBefore(':').removePrefix("@")
                                    }
                                    stringResource(R.string.timeline_typing_subtitle, names.joinToString(", "))
                                }
                                summary.isEncrypted -> stringResource(
                                    R.string.timeline_members_encrypted,
                                    summary.memberCount.coerceAtLeast(1)
                                )
                                summary.canonicalAlias != null -> summary.canonicalAlias
                                else -> stringResource(
                                    R.string.timeline_members_count,
                                    summary.memberCount.coerceAtLeast(1)
                                )
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (summary.typingUserIds.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = {
                        haptics.click()
                        onOpenRoomInfo()
                    }) {
                        Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.timeline_room_info))
                    }
                }
            }

            if (isUploadingMedia) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SecuexSpacing.md)
                )
            }
        }

        // Tap-outside scrim to close the floating M3E attach dock
        BackHandler(enabled = showAttachMenu) {
            showAttachMenu = false
        }
        AnimatedVisibility(
            visible = showAttachMenu,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = fadeOut(animationSpec = tween(durationMillis = 140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showAttachMenu = false }
            )
        }

        // Expressive Floating Bottom Composer Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
        ) {
            // Animated Scroll-to-Bottom Button floating above dock
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollToBottom,
                    enter = fadeIn() + scaleIn(
                        initialScale = 0.7f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut() + scaleOut(targetScale = 0.7f),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Surface(
                        onClick = {
                            haptics.tick()
                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        },
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        tonalElevation = 6.dp,
                        shadowElevation = 0.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.timeline_scroll_latest),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Measured inner dock (typing pill + reply/edit/attach banners + composer)
            // keeps LazyColumn bottom clearance exact so nothing overlaps the latest message.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { bottomDockHeightPx = it.height },
                verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
            ) {
            // Typing Indicator Pill
            AnimatedVisibility(
                visible = summary.typingUserIds.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val typingNames = summary.typingUserIds.map { uid ->
                    roomData.members[uid]?.displayName ?: uid.substringBefore(':').removePrefix("@")
                }
                TypingIndicatorPill(
                    label = stringResource(R.string.timeline_typing_pill, typingNames.joinToString(", "))
                )
            }

            // Pending Attachment Preview Card (Photo or File)
            AnimatedVisibility(
                visible = pendingAttachment != null,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                pendingAttachment?.let { attachment ->
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 4.dp,
                        shadowElevation = 0.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(SecuexSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                        ) {
                            if (attachment.isPhoto) {
                                AsyncImage(
                                    model = attachment.uri,
                                    contentDescription = "Selected photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(MaterialTheme.shapes.large)
                                )
                            } else {
                                Surface(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = iconForFile(attachment.name, null),
                                            contentDescription = null,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (attachment.isPhoto) {
                                        stringResource(R.string.timeline_photo_attachment)
                                    } else {
                                        attachment.name
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (attachment.isPhoto) {
                                        stringResource(R.string.timeline_photo_hint)
                                    } else {
                                        formatFileSize(attachment.sizeBytes)
                                            ?: stringResource(R.string.timeline_file_attachment)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { pendingAttachment = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.timeline_remove_attachment)
                                )
                            }
                        }
                    }
                }
            }

            // Editing Banner
            AnimatedVisibility(
                visible = editingMessage != null,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                editingMessage?.let { target ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(22.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 0.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.timeline_editing_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = target.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                onSetEditing(null)
                                draft = savedDraft
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.timeline_cancel_edit))
                            }
                        }
                    }
                }
            }

            // Reply Banner
            AnimatedVisibility(
                visible = replyingTo != null,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                replyingTo?.let { target ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(22.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 0.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(32.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.timeline_replying_to, target.senderName),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = target.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onSetReply(null) }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.timeline_cancel_reply))
                            }
                        }
                    }
                }
            }

            // M3E Floating Attachment Picker Dock
            AnimatedVisibility(
                visible = showAttachMenu,
                enter = expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + scaleIn(
                    initialScale = 0.84f,
                    transformOrigin = TransformOrigin(0.14f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Bottom,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + scaleOut(
                    targetScale = 0.86f,
                    transformOrigin = TransformOrigin(0.14f, 1f),
                    animationSpec = tween(durationMillis = 140)
                ) + fadeOut(animationSpec = tween(durationMillis = 140))
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 0.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                showAttachMenu = false
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = MaterialShapes.Clover4Leaf.toShape(),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.timeline_attach_photo),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                showAttachMenu = false
                                filePicker.launch(arrayOf("*/*"))
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.timeline_attach_file),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Floating Pill Composer (morphs into M3E live voice recorder)
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = if (isRecordingVoice) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = isRecordingVoice,
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    },
                    label = "composerModeMorph"
                ) { recording ->
                    if (recording) {
                        VoiceRecordingBar(
                            elapsedMs = recordingElapsedMs,
                            amplitudes = liveAmplitudes,
                            onCancel = {
                                haptics.tick()
                                voiceRecorder.cancel()
                                isRecordingVoice = false
                            },
                            onSend = {
                                val result = voiceRecorder.stopAndFinalize()
                                isRecordingVoice = false
                                if (result != null) {
                                    haptics.messageSent()
                                    onSendVoice(result)
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(0)
                                    }
                                } else {
                                    haptics.error()
                                    onFeedbackMessage(context.getString(R.string.voice_too_short))
                                }
                            }
                        )
                    } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val attachBg by animateColorAsState(
                        targetValue = if (showAttachMenu) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        label = "attachBtnBg"
                    )
                    val attachFg by animateColorAsState(
                        targetValue = if (showAttachMenu) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        label = "attachBtnFg"
                    )
                    val attachScale by animateFloatAsState(
                        targetValue = if (showAttachMenu) 1.06f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "attachBtnScale"
                    )
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val attachShape = MaterialShapes.Cookie4Sided.toShape()
                        Surface(
                            shape = attachShape,
                            color = attachBg,
                            contentColor = attachFg,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .scale(attachScale)
                                .clip(attachShape)
                                .clickable(enabled = !isUploadingMedia) {
                                    val opening = !showAttachMenu
                                    haptics.attachToggle(opening)
                                    showAttachMenu = opening
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = showAttachMenu,
                                    transitionSpec = {
                                        (scaleIn(initialScale = 0.55f) + fadeIn(tween(150))) togetherWith
                                            (scaleOut(targetScale = 0.55f) + fadeOut(tween(120)))
                                    },
                                    label = "attachIconMorph"
                                ) { open ->
                                    Icon(
                                        imageVector = if (open) Icons.Rounded.Close else Icons.Rounded.AttachFile,
                                        contentDescription = stringResource(R.string.timeline_attach),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 140.dp)
                            .padding(vertical = 10.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = if (pendingAttachment != null) {
                                    stringResource(R.string.timeline_caption_hint)
                                } else {
                                    stringResource(R.string.timeline_message_hint, summary.name)
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = {
                                if (showAttachMenu) showAttachMenu = false
                                draft = it
                                onComposerTextChanged(it)
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val canSend = draft.isNotBlank() || pendingAttachment != null
                    val showMic = !canSend && editingMessage == null
                    val sendScale by animateFloatAsState(
                        targetValue = if (canSend || showMic) 1f else 0.9f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "sendBtnScale"
                    )
                    val sendBg by animateColorAsState(
                        targetValue = when {
                            canSend -> MaterialTheme.colorScheme.primary
                            showMic -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        label = "sendBtnColor"
                    )
                    val sendFg by animateColorAsState(
                        targetValue = when {
                            canSend -> MaterialTheme.colorScheme.onPrimary
                            showMic -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        label = "sendBtnFg"
                    )

                    FilledIconButton(
                        onClick = {
                            if (showMic) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    startVoiceRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                return@FilledIconButton
                            }
                            haptics.messageSent()
                            val chosen = pendingAttachment
                            val editTarget = editingMessage
                            val toSend = draft
                            draft = ""
                            pendingAttachment = null
                            if (editTarget != null) {
                                onEditMessage(editTarget, toSend)
                                draft = savedDraft
                            } else if (chosen != null) {
                                val caption = toSend.takeIf { it.isNotBlank() }
                                onComposerTextChanged("")
                                if (chosen.isPhoto) {
                                    onPickImage(chosen.uri, caption)
                                } else {
                                    onPickFile(chosen.uri, caption)
                                }
                            } else {
                                onSendMessage(toSend)
                            }
                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        },
                        enabled = (canSend || showMic) && !isUploadingMedia,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = sendBg,
                            contentColor = sendFg,
                            disabledContainerColor = sendBg,
                            disabledContentColor = sendFg
                        ),
                        modifier = Modifier.scale(sendScale)
                    ) {
                        AnimatedContent(
                            targetState = showMic,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.6f) + fadeIn(tween(120))) togetherWith
                                    (scaleOut(targetScale = 0.6f) + fadeOut(tween(100)))
                            },
                            label = "sendMicMorph"
                        ) { isMic ->
                            Icon(
                                imageVector = if (isMic) Icons.Rounded.Mic else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (isMic) stringResource(R.string.voice_record_action) else "Send"
                            )
                        }
                    }
                }
                    }
                }
            }
            }
        }
    }

    // M3E Message Action Bottom Sheet
    actionTargetMessage?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { actionTargetMessage = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            val actions = buildList {
                add(
                    SheetActionItem(
                        label = stringResource(R.string.timeline_action_reply),
                        icon = Icons.AutoMirrored.Rounded.Reply,
                        onClick = {
                            onSetReply(target)
                            actionTargetMessage = null
                        }
                    )
                )
                if (target.senderId == myUserId &&
                    target.msgType == "m.text" &&
                    target.deliveryStatus == DeliveryStatus.SENT
                ) {
                    add(
                        SheetActionItem(
                            label = stringResource(R.string.timeline_action_edit),
                            icon = Icons.Rounded.Edit,
                            onClick = {
                                onSetEditing(target)
                                actionTargetMessage = null
                            }
                        )
                    )
                }
                add(
                    SheetActionItem(
                        label = stringResource(R.string.timeline_action_copy),
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Message", target.body))
                            actionTargetMessage = null
                            onFeedbackMessage(context.getString(R.string.timeline_copied))
                        }
                    )
                )
                if (target.mediaMxcUrl != null || target.mediaEncryptedFileJson != null || target.localPreviewUri != null) {
                    add(
                        SheetActionItem(
                            label = stringResource(R.string.timeline_action_save_downloads),
                            icon = Icons.Rounded.Download,
                            onClick = {
                                onForceSaveFile(target)
                                actionTargetMessage = null
                            }
                        )
                    )
                    add(
                        SheetActionItem(
                            label = stringResource(R.string.timeline_action_open_file),
                            icon = Icons.Rounded.Description,
                            onClick = {
                                onOpenFile(target)
                                actionTargetMessage = null
                            }
                        )
                    )
                }
                if (target.deliveryStatus == DeliveryStatus.FAILED) {
                    add(
                        SheetActionItem(
                            label = stringResource(R.string.timeline_action_retry),
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                onRetryMessage(target)
                                actionTargetMessage = null
                            }
                        )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = SecuexSpacing.md)
                    .padding(bottom = SecuexSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // M3E Floating Reaction Pill + expandable full emoji picker
                var isEmojiPickerExpanded by remember(target.eventId) { mutableStateOf(false) }
                val activeQuickReactions = quickReactions.ifEmpty { DEFAULT_QUICK_REACTIONS }
                val arrowRotation by animateFloatAsState(
                    targetValue = if (isEmojiPickerExpanded) 180f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "reaction_expand_arrow"
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val renderReactionButton: @Composable (String) -> Unit = { emoji ->
                        val reacted = target.reactions.any { it.emoji == emoji && it.reactedByMe }
                        Surface(
                            onClick = {
                                haptics.reaction()
                                onToggleReaction(target, emoji)
                                actionTargetMessage = null
                            },
                            shape = if (reacted) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                            color = if (reacted) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activeQuickReactions.size <= 6) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                activeQuickReactions.forEach { renderReactionButton(it) }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                activeQuickReactions.forEach { renderReactionButton(it) }
                            }
                        }
                        Surface(
                            onClick = {
                                haptics.click()
                                isEmojiPickerExpanded = !isEmojiPickerExpanded
                            },
                            shape = CircleShape,
                            color = if (isEmojiPickerExpanded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (isEmojiPickerExpanded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(
                                        if (isEmojiPickerExpanded) {
                                            R.string.reaction_picker_collapse
                                        } else {
                                            R.string.reaction_picker_expand
                                        }
                                    ),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .rotate(arrowRotation)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isEmojiPickerExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    ReactionEmojiPickerPanel(
                        excludedQuickReactions = activeQuickReactions.toSet(),
                        reactedByMe = target.reactions.filter { it.reactedByMe }.map { it.emoji }.toSet(),
                        onEmojiSelected = { emoji ->
                            haptics.reaction()
                            onToggleReaction(target, emoji)
                            actionTargetMessage = null
                        }
                    )
                }

                // Target message context snippet + actions (collapsed while full emoji picker is open)
                AnimatedVisibility(
                    visible = !isEmojiPickerExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = target.senderName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = senderAccentColor(target.senderId),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = formatMessageTime(target.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (target.msgType == "m.redacted") {
                                    stringResource(R.string.timeline_redacted_placeholder)
                                } else {
                                    target.body
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // M3E Segmented Grouped Action Cards
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    actions.forEachIndexed { index, item ->
                        Surface(
                            onClick = item.onClick,
                            shape = groupedSheetShape(index, actions.size),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Standalone M3E Destructive Delete Pill
                if (target.senderId == myUserId &&
                    target.msgType != "m.redacted" &&
                    target.deliveryStatus == DeliveryStatus.SENT
                ) {
                    Surface(
                        onClick = {
                            onDeleteMessage(target)
                            actionTargetMessage = null
                        },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.timeline_action_delete),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
                    }
                }
            }
        }
    }

    // M3E Fullscreen Image Gallery Viewer
    selectedGalleryEventId?.let { activeId ->
        val idx = galleryItems.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        if (galleryItems.isNotEmpty()) {
            ExpressiveMediaViewer(
                items = galleryItems,
                initialIndex = idx,
                onDismiss = { selectedGalleryEventId = null },
                onFeedbackMessage = onFeedbackMessage
            )
        }
    }
}

@Composable
private fun TypingIndicatorPill(
    label: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "typingDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typingPhase"
    )

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { idx ->
                    val offsetY = sin(phase - idx * 0.9f) * 2.5f
                    Box(
                        modifier = Modifier
                            .offset(y = offsetY.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DateDividerPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MessageBubbleRow(
    message: TimelineMessage,
    isMine: Boolean,
    isDirectRoom: Boolean,
    homeserverUrl: String,
    isFileDownloaded: Boolean = false,
    showSenderName: Boolean,
    showAvatar: Boolean,
    groupedTop: Boolean,
    groupedBottom: Boolean,
    onLongClick: () -> Unit,
    onDoubleTap: () -> Unit = {},
    onSwipeReply: () -> Unit,
    onReactionTap: (String) -> Unit,
    onRetry: () -> Unit,
    onImageClick: () -> Unit,
    onFileClick: () -> Unit,
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    onVoicePlayPause: () -> Unit = {},
    onVoiceSeek: (Float) -> Unit = {},
    onVoiceCycleSpeed: () -> Unit = {},
    voiceTranscriptState: VoiceTranscriptUiState? = null,
    onTranscribeVoice: (Boolean) -> Unit = {},
    onCopyTranscript: (String) -> Unit = {},
    onClearTranscript: () -> Unit = {}
) {
    val outerCorner = 22.dp
    val innerCorner = 6.dp

    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = outerCorner,
            topEnd = if (groupedTop) innerCorner else outerCorner,
            bottomStart = outerCorner,
            bottomEnd = if (groupedBottom) innerCorner else 4.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (groupedTop) innerCorner else outerCorner,
            topEnd = outerCorner,
            bottomStart = if (groupedBottom) innerCorner else 4.dp,
            bottomEnd = outerCorner
        )
    }

    val bubbleColor = when {
        message.msgType == "m.encrypted" || message.msgType == "m.redacted" ->
            MaterialTheme.colorScheme.surfaceContainer
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = when {
        message.msgType == "m.encrypted" || message.msgType == "m.redacted" ->
            MaterialTheme.colorScheme.onSurfaceVariant
        isMine -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    val imageModel: Any? = if (message.msgType == "m.image") {
        MxcUrlResolver.toDownloadUrl(message.mediaMxcUrl, homeserverUrl) ?: message.localPreviewUri
    } else null
    val hasImage = imageModel != null
    val showImageCaption = hasImage && message.body.isNotBlank() &&
        !message.body.matches(Regex("^.+\\.(jpg|jpeg|png|webp|gif)$", RegexOption.IGNORE_CASE))

    val canSwipeReply = message.msgType != "m.redacted"
    val offsetX = remember(message.eventId) { Animatable(0f) }
    val density = LocalDensity.current
    val haptics = LocalSecuexHaptics.current
    val swipeScope = rememberCoroutineScope()
    val replyThresholdPx = with(density) { 58.dp.toPx() }
    val maxSwipePx = with(density) { 88.dp.toPx() }
    var thresholdCrossed by remember(message.eventId) { mutableStateOf(false) }

    val swipeModifier = if (canSwipeReply) {
        Modifier.pointerInput(message.eventId, isMine) {
            detectHorizontalDragGestures(
                onDragStart = {
                    thresholdCrossed = false
                },
                onHorizontalDrag = { change, dragAmount ->
                    val next = if (isMine) {
                        (offsetX.value + dragAmount).coerceIn(0f, maxSwipePx)
                    } else {
                        (offsetX.value + dragAmount).coerceIn(-maxSwipePx, 0f)
                    }
                    if (next != offsetX.value) {
                        change.consume()
                        swipeScope.launch { offsetX.snapTo(next) }
                    }
                    val reached = abs(next) >= replyThresholdPx
                    if (reached && !thresholdCrossed) {
                        thresholdCrossed = true
                        haptics.swipeLatch()
                    } else if (!reached && thresholdCrossed) {
                        thresholdCrossed = false
                    }
                },
                onDragEnd = {
                    val triggerReply = abs(offsetX.value) >= replyThresholdPx
                    thresholdCrossed = false
                    if (triggerReply) {
                        onSwipeReply()
                    }
                    swipeScope.launch {
                        offsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                },
                onDragCancel = {
                    thresholdCrossed = false
                    swipeScope.launch {
                        offsetX.animateTo(0f)
                    }
                }
            )
        }
    } else {
        Modifier
    }

    val swipeProgress = (abs(offsetX.value) / replyThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(swipeModifier)
    ) {
        if (swipeProgress > 0.02f) {
            Surface(
                shape = CircleShape,
                color = if (swipeProgress >= 1f) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (swipeProgress >= 1f) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .align(if (isMine) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 10.dp)
                    .size(34.dp)
                    .scale(0.55f + 0.45f * swipeProgress)
                    .alpha(swipeProgress)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = stringResource(R.string.timeline_action_reply),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) },
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
        if (!isMine && !isDirectRoom) {
            if (showAvatar) {
                SecuexAvatar(
                    name = message.senderName,
                    seedKey = message.senderId,
                    mxcUrl = message.senderAvatarMxc,
                    homeserverUrl = homeserverUrl,
                    size = 30.dp,
                    shapeKind = AvatarShapeKind.CIRCLE
                )
            } else {
                Spacer(modifier = Modifier.width(30.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            if (showSenderName) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = senderAccentColor(message.senderId),
                    modifier = Modifier.padding(start = 10.dp, bottom = 3.dp)
                )
            }

            Surface(
                shape = bubbleShape,
                color = bubbleColor,
                modifier = Modifier
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = {
                            if (message.deliveryStatus == DeliveryStatus.FAILED) {
                                onRetry()
                            }
                        },
                        onDoubleClick = onDoubleTap,
                        onLongClick = onLongClick
                    )
            ) {
                val isCompactShortText = !hasImage &&
                    message.msgType == "m.text" &&
                    message.replyToEventId == null &&
                    message.reactions.isEmpty() &&
                    message.body.length <= 24 &&
                    !message.body.contains('\n')

                Column(
                    modifier = Modifier
                        .then(
                            if (message.reactions.isNotEmpty() && !hasImage) {
                                Modifier.width(IntrinsicSize.Max)
                            } else {
                                Modifier
                            }
                        )
                        .padding(
                            horizontal = if (hasImage) 3.dp else 12.dp,
                            vertical = when {
                                hasImage -> 3.dp
                                isCompactShortText -> 7.dp
                                else -> 9.dp
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Quoted Reply Block
                    if (message.replyToEventId != null) {
                        val quoteBg = if (isMine) {
                            textColor.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                        }
                        val quoteAccent = if (isMine) {
                            textColor
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        val quoteBodyColor = if (isMine) {
                            textColor.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = quoteBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (hasImage) 4.dp else 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(26.dp)
                                        .background(quoteAccent.copy(alpha = if (isMine) 0.85f else 1f), CircleShape)
                                )
                                Column {
                                    Text(
                                        text = message.replyToSenderName ?: stringResource(R.string.timeline_quoted_message),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = quoteAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = message.replyToBody ?: stringResource(R.string.timeline_original_event),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = quoteBodyColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Expressive Media Card
                    if (hasImage) {
                        val knownRatio = if (message.mediaWidth != null && message.mediaHeight != null && message.mediaHeight > 0) {
                            (message.mediaWidth.toFloat() / message.mediaHeight.toFloat()).coerceIn(0.55f, 1.85f)
                        } else {
                            null
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (knownRatio != null) {
                                        Modifier
                                            .aspectRatio(knownRatio)
                                            .heightIn(max = 320.dp)
                                    } else {
                                        Modifier.heightIn(min = 140.dp, max = 320.dp)
                                    }
                                )
                                .clip(RoundedCornerShape(19.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .clickable(onClick = onImageClick)
                        ) {
                            SubcomposeAsyncImage(
                                model = imageModel,
                                contentDescription = message.body,
                                contentScale = ContentScale.Crop,
                                modifier = if (knownRatio != null) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 140.dp, max = 320.dp)
                                },
                                loading = {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ContainedLoadingIndicator(modifier = Modifier.size(44.dp))
                                    }
                                },
                                error = {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BrokenImage,
                                            contentDescription = "Failed to load image",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            )

                            if (message.deliveryStatus == DeliveryStatus.SENDING) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ContainedLoadingIndicator(modifier = Modifier.size(48.dp))
                                }
                            }

                            if (!showImageCaption) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = formatMessageTime(message.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                        if (isMine && message.deliveryStatus == DeliveryStatus.SENDING) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = "Sending",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Body text
                    if (message.msgType == "m.encrypted") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.timeline_encrypted_placeholder),
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = textColor
                            )
                        }
                    } else if (!hasImage && message.msgType == "m.audio") {
                        val trackKey = message.localTxnId ?: message.eventId
                        val isActiveTrack = voicePlaybackState.activeEventId == trackKey
                        val isLoadingTrack = voicePlaybackState.loadingEventId == trackKey
                        val isPlayingTrack = isActiveTrack && voicePlaybackState.isPlaying
                        val displayDurationMs = if (isActiveTrack && voicePlaybackState.durationMs > 0L) {
                            voicePlaybackState.durationMs
                        } else {
                            message.audioDurationMs ?: 0L
                        }
                        val progress = if (isActiveTrack && displayDurationMs > 0L) {
                            (voicePlaybackState.positionMs.toFloat() / displayDurationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val bars = remember(message.eventId, message.audioWaveform) {
                            normalizeWaveformForDisplay(message.audioWaveform, trackKey)
                        }
                        VoiceMessageBubbleContent(
                            isMine = isMine,
                            textColor = textColor,
                            bars = bars,
                            progress = progress,
                            isPlaying = isPlayingTrack,
                            isLoading = isLoadingTrack || message.deliveryStatus == DeliveryStatus.SENDING,
                            isActive = isActiveTrack,
                            currentTimeLabel = if (isActiveTrack) {
                                formatVoiceDuration(voicePlaybackState.positionMs)
                            } else if (displayDurationMs > 0L) {
                                formatVoiceDuration(displayDurationMs)
                            } else {
                                stringResource(R.string.voice_message_label)
                            },
                            speed = voicePlaybackState.speed,
                            onPlayPause = onVoicePlayPause,
                            onSeek = onVoiceSeek,
                            onCycleSpeed = onVoiceCycleSpeed,
                            transcriptState = voiceTranscriptState,
                            onTranscribeClick = { onTranscribeVoice(false) },
                            onRetryTranscribe = { onTranscribeVoice(true) },
                            onCopyTranscript = onCopyTranscript,
                            onClearTranscript = onClearTranscript
                        )
                        if (message.reactions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ReactionChipsInsideBubble(
                                    reactions = message.reactions,
                                    isMine = isMine,
                                    onReactionTap = onReactionTap,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 10.dp)
                                )
                                MessageMetadataFooter(
                                    message = message,
                                    isMine = isMine,
                                    textColor = textColor
                                )
                            }
                        } else {
                            MessageMetadataFooter(
                                message = message,
                                isMine = isMine,
                                textColor = textColor,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    } else if (!hasImage && (message.msgType == "m.file" || message.msgType == "m.video")) {
                        val displayFilename = message.mediaFilename?.takeIf { it.isNotBlank() } ?: message.body
                        val subtitleParts = buildList {
                            val ext = displayFilename.substringAfterLast('.', "")
                                .takeIf { it.isNotBlank() && it.length <= 6 && !it.contains(' ') }
                                ?.uppercase()
                            if (ext != null) add(ext)
                            formatFileSize(message.mediaSizeBytes)?.let { add(it) }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.58f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = onFileClick,
                                    onDoubleClick = onDoubleTap,
                                    onLongClick = onLongClick
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (message.deliveryStatus == DeliveryStatus.SENDING) {
                                            ContainedLoadingIndicator(modifier = Modifier.size(26.dp))
                                        } else {
                                            Icon(
                                                imageVector = iconForFile(message.body, message.mediaMimeType),
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = message.body,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = textColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subtitleParts.isNotEmpty()) {
                                        Text(
                                            text = subtitleParts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isFileDownloaded) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    contentColor = if (isFileDownloaded) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isFileDownloaded) {
                                                Icons.AutoMirrored.Rounded.OpenInNew
                                            } else {
                                                Icons.Rounded.Download
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (message.reactions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ReactionChipsInsideBubble(
                                    reactions = message.reactions,
                                    isMine = isMine,
                                    onReactionTap = onReactionTap,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 10.dp)
                                )
                                MessageMetadataFooter(
                                    message = message,
                                    isMine = isMine,
                                    textColor = textColor
                                )
                            }
                        } else {
                            MessageMetadataFooter(
                                message = message,
                                isMine = isMine,
                                textColor = textColor,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    } else if (!hasImage || showImageCaption) {
                        val linkColor = if (isMine) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                        val annotatedBody = rememberLinkifiedMessage(message.body, linkColor)
                        if (isCompactShortText) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = annotatedBody,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor
                                )
                                MessageMetadataFooter(
                                    message = message,
                                    isMine = isMine,
                                    textColor = textColor
                                )
                            }
                        } else {
                            Text(
                                text = if (message.msgType == "m.redacted") {
                                    AnnotatedString(stringResource(R.string.timeline_redacted_placeholder))
                                } else {
                                    annotatedBody
                                },
                                style = if (message.msgType == "m.redacted") {
                                    MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic)
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                                color = textColor,
                                modifier = Modifier.padding(horizontal = if (hasImage) 8.dp else 0.dp)
                            )
                            if (message.reactions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = if (hasImage) 8.dp else 0.dp,
                                            end = if (hasImage) 8.dp else 0.dp,
                                            top = 0.dp,
                                            bottom = if (hasImage) 3.dp else 0.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ReactionChipsInsideBubble(
                                        reactions = message.reactions,
                                        isMine = isMine,
                                        onReactionTap = onReactionTap,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .padding(end = 10.dp)
                                    )
                                    MessageMetadataFooter(
                                        message = message,
                                        isMine = isMine,
                                        textColor = textColor
                                    )
                                }
                            } else {
                                MessageMetadataFooter(
                                    message = message,
                                    isMine = isMine,
                                    textColor = textColor,
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .padding(
                                            horizontal = if (hasImage) 8.dp else 0.dp,
                                            vertical = if (hasImage) 2.dp else 0.dp
                                        )
                                )
                            }
                        }
                    } else if (message.reactions.isNotEmpty()) {
                        ReactionChipsInsideBubble(
                            reactions = message.reactions,
                            isMine = isMine,
                            onReactionTap = onReactionTap,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (message.deliveryStatus == DeliveryStatus.FAILED) {
                TextButton(
                    onClick = onRetry,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.timeline_failed_retry),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        }
    }
}

private val URL_REGEX = Regex("(https?://[^\\s<>()]+)")

@Composable
private fun rememberLinkifiedMessage(text: String, linkColor: Color): AnnotatedString {
    return remember(text, linkColor) {
        buildAnnotatedString {
            append(text)
            val linkStyle = TextLinkStyles(
                style = SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline
                )
            )
            URL_REGEX.findAll(text).forEach { match ->
                val rawUrl = match.value.trimEnd('.', ',', ';', '!', '?')
                val endIdx = match.range.first + rawUrl.length
                if (endIdx > match.range.first) {
                    addLink(
                        url = LinkAnnotation.Url(url = rawUrl, styles = linkStyle),
                        start = match.range.first,
                        end = endIdx
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageMetadataFooter(
    message: TimelineMessage,
    isMine: Boolean,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (message.isEdited) {
            Text(
                text = stringResource(R.string.timeline_edited),
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.65f)
            )
        }
        Text(
            text = formatMessageTime(message.timestamp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.7f)
        )
        if (isMine) {
            when (message.deliveryStatus) {
                DeliveryStatus.SENDING -> Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = "Sending",
                    tint = textColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
                DeliveryStatus.FAILED -> Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Failed",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
                DeliveryStatus.SENT -> Unit
            }
        }
    }
}

private data class SheetActionItem(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

private fun groupedSheetShape(index: Int, total: Int): RoundedCornerShape = when {
    total <= 1 -> RoundedCornerShape(22.dp)
    index == 0 -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
    else -> RoundedCornerShape(6.dp)
}

private fun isSameDay(ts1: Long, ts2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = ts1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = ts2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
        c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

private data class PendingComposerAttachment(
    val uri: Uri,
    val isPhoto: Boolean,
    val name: String,
    val sizeBytes: Long?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReactionChipsInsideBubble(
    reactions: List<MessageReaction>,
    isMine: Boolean,
    onReactionTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        reactions.forEach { reaction ->
            val chipColor = when {
                reaction.reactedByMe -> MaterialTheme.colorScheme.primary
                isMine -> MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            }
            val countColor = when {
                reaction.reactedByMe -> MaterialTheme.colorScheme.onPrimary
                isMine -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = CircleShape,
                color = chipColor,
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (reaction.reactedByMe) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    }
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onReactionTap(reaction.emoji) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(text = reaction.emoji, style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = reaction.count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = countColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VoiceRecordingBar(
    elapsedMs: Long,
    amplitudes: List<Float>,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "recPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recDotAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onCancel) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.voice_cancel),
                tint = MaterialTheme.colorScheme.error
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
            Text(
                text = formatVoiceDuration(elapsedMs),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(28.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val padded = if (amplitudes.size < 20) {
                List(20 - amplitudes.size) { 0.1f } + amplitudes
            } else {
                amplitudes.takeLast(20)
            }
            padded.forEach { amp ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height((4f + 22f * amp.coerceIn(0.08f, 1f)).dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
        FilledIconButton(
            onClick = onSend,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Send"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VoiceMessageBubbleContent(
    isMine: Boolean,
    textColor: Color,
    bars: List<Float>,
    progress: Float,
    isPlaying: Boolean,
    isLoading: Boolean,
    isActive: Boolean,
    currentTimeLabel: String,
    speed: Float,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    transcriptState: VoiceTranscriptUiState? = null,
    onTranscribeClick: () -> Unit = {},
    onRetryTranscribe: () -> Unit = {},
    onCopyTranscript: (String) -> Unit = {},
    onClearTranscript: () -> Unit = {}
) {
    val activeBarColor = MaterialTheme.colorScheme.primary
    val inactiveBarColor = textColor.copy(alpha = 0.25f)
    val playBtnColor = if (isPlaying) {
        MaterialTheme.colorScheme.primary
    } else if (isMine) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val playBtnContent = if (isPlaying || isMine) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val playShape = if (isPlaying) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    val isTranscribing = transcriptState is VoiceTranscriptUiState.Decoding ||
        transcriptState is VoiceTranscriptUiState.Transcribing
    val isTranscriptExpanded = (transcriptState as? VoiceTranscriptUiState.Ready)?.expanded == true

    Column(
        modifier = Modifier.widthIn(min = 216.dp, max = 284.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = playShape,
                color = playBtnColor,
                contentColor = playBtnContent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(playShape)
                    .clickable(enabled = !isLoading, onClick = onPlayPause)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isLoading) {
                        ContainedLoadingIndicator(modifier = Modifier.size(26.dp))
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.voice_pause else R.string.voice_play
                            ),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .pointerInput(bars.size, isActive) {
                            detectTapGestures { offset ->
                                if (isActive && size.width > 0) {
                                    onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                                } else {
                                    onPlayPause()
                                }
                            }
                        },
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bars.forEachIndexed { idx, value ->
                        val barFrac = (idx.toFloat() + 0.5f) / bars.size.coerceAtLeast(1).toFloat()
                        val played = isActive && barFrac <= progress
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((4f + 22f * value.coerceIn(0.14f, 1f)).dp)
                                .clip(CircleShape)
                                .background(if (played) activeBarColor else inactiveBarColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentTimeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = textColor.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                    if (isActive) {
                        val speedText = when {
                            speed < 1.25f -> "1×"
                            speed < 1.75f -> "1.5×"
                            else -> "2×"
                        }
                        Surface(
                            shape = CircleShape,
                            color = textColor.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onCycleSpeed)
                        ) {
                            Text(
                                text = speedText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    // M3E compact Transcribe / Toggle Transcript pill
                    Surface(
                        shape = if (isTranscribing) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                        color = if (isTranscriptExpanded || isTranscribing) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            textColor.copy(alpha = 0.12f)
                        },
                        contentColor = if (isTranscriptExpanded || isTranscribing) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            textColor
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onTranscribeClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isTranscribing -> Icons.Rounded.Close
                                    isTranscriptExpanded -> Icons.Rounded.ExpandLess
                                    else -> Icons.Rounded.Subtitles
                                },
                                contentDescription = stringResource(R.string.asr_transcribe_action),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = when {
                                    transcriptState is VoiceTranscriptUiState.Decoding -> "…"
                                    transcriptState is VoiceTranscriptUiState.Transcribing ->
                                        "${(transcriptState.progress * 100).toInt()}%"
                                    else -> "→A"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = transcriptState != null && (transcriptState !is VoiceTranscriptUiState.Ready || transcriptState.expanded)) {
            val transcriptBg = if (isMine) {
                textColor.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
            }
            val transcriptChipBg = if (isMine) {
                textColor.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
            }
            when (val st = transcriptState) {
                is VoiceTranscriptUiState.Decoding -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = transcriptBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.asr_status_decoding),
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.85f)
                            )
                            LinearWavyProgressIndicator(
                                color = textColor,
                                trackColor = textColor.copy(alpha = 0.22f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                is VoiceTranscriptUiState.Transcribing -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = transcriptBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.asr_status_transcribing, (st.progress * 100).toInt()),
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.85f)
                            )
                            LinearWavyProgressIndicator(
                                progress = { st.progress.coerceIn(0f, 1f) },
                                color = textColor,
                                trackColor = textColor.copy(alpha = 0.22f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                is VoiceTranscriptUiState.Ready -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = transcriptBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = st.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = transcriptChipBg
                                ) {
                                    Text(
                                        text = languageDisplayName(st.languageCode),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.88f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.timeline_action_copy),
                                    tint = textColor.copy(alpha = 0.84f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable { onCopyTranscript(st.text) }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.asr_retry_action),
                                    tint = textColor.copy(alpha = 0.84f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onRetryTranscribe)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.asr_clear_transcript),
                                    tint = textColor.copy(alpha = 0.78f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onClearTranscript)
                                )
                            }
                        }
                    }
                }

                is VoiceTranscriptUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = st.message,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.asr_retry_action),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onRetryTranscribe)
                            )
                        }
                    }
                }

                null -> Unit
            }
        }
    }
}

private fun readUriMetadata(context: Context, uri: Uri): Pair<String?, Long?> {
    var name: String? = null
    var size: Long? = null
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx).takeIf { it > 0L }
                }
            }
        }
    }
    return name to size
}

private fun formatFileSize(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes < kb -> "$bytes B"
        bytes < mb -> String.format(java.util.Locale.getDefault(), "%.1f KB", bytes / kb)
        bytes < gb -> String.format(java.util.Locale.getDefault(), "%.1f MB", bytes / mb)
        else -> String.format(java.util.Locale.getDefault(), "%.2f GB", bytes / gb)
    }
}

private fun iconForFile(filename: String, mimeType: String?) = when {
    mimeType?.startsWith("audio/") == true -> Icons.Rounded.AudioFile
    mimeType?.startsWith("video/") == true -> Icons.Rounded.VideoFile
    mimeType == "application/pdf" || filename.endsWith(".pdf", ignoreCase = true) -> Icons.Rounded.PictureAsPdf
    mimeType?.contains("zip") == true || filename.endsWith(".zip", ignoreCase = true) ||
        filename.endsWith(".rar", ignoreCase = true) || filename.endsWith(".7z", ignoreCase = true) -> Icons.Rounded.FolderZip
    mimeType?.startsWith("image/") == true -> Icons.Rounded.Image
    else -> Icons.Rounded.Description
}
