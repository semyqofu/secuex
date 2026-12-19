package com.semyqofu.secuex.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.semyqofu.secuex.matrix.DEFAULT_QUICK_REACTIONS
import com.semyqofu.secuex.matrix.DEFAULT_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.DeliveryStatus
import com.semyqofu.secuex.matrix.MAX_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MIN_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MxcUrlResolver
import com.semyqofu.secuex.matrix.RoomStateData
import com.semyqofu.secuex.matrix.TimelineMessage
import com.semyqofu.secuex.ui.components.AvatarShapeKind
import com.semyqofu.secuex.ui.components.ExpressiveMediaViewer
import com.semyqofu.secuex.ui.components.MediaGalleryItem
import com.semyqofu.secuex.ui.components.SecuexAvatar
import com.semyqofu.secuex.ui.components.formatDateDivider
import com.semyqofu.secuex.ui.components.formatMessageTime
import com.semyqofu.secuex.ui.components.senderAccentColor
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import kotlinx.coroutines.launch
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
    downloadedFileKeys: Set<String> = emptySet(),
    quickReactions: List<String> = DEFAULT_QUICK_REACTIONS,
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
    val clampedStepDp = scrollHapticStepDp.coerceIn(MIN_SCROLL_HAPTIC_STEP_DP, MAX_SCROLL_HAPTIC_STEP_DP)
    val scrollDetentStepPx = with(scrollDensity) { clampedStepDp.dp.toPx() }
    val scrollHapticConnection = remember(haptics, scrollHapticsEnabled, scrollDetentStepPx) {
        object : NestedScrollConnection {
            private var accumulatedPx = 0f
            private var lastDirection = 0f
            private var lastFrameMs = 0L
            private var userInitiatedScroll = false

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!scrollHapticsEnabled || !haptics.enabled) return Offset.Zero
                val dy = consumed.y
                if (abs(dy) < 0.5f) return Offset.Zero

                if (source == NestedScrollSource.UserInput) {
                    userInitiatedScroll = true
                } else if (!userInitiatedScroll) {
                    return Offset.Zero
                }

                val dir = if (dy > 0f) 1f else -1f
                if (lastDirection != 0f && dir != lastDirection) {
                    accumulatedPx = 0f
                }
                lastDirection = dir

                val nowMs = SystemClock.elapsedRealtime()
                val dtMs = (nowMs - lastFrameMs).coerceIn(8L, 120L)
                lastFrameMs = nowMs

                // Velocity-coupled amplitude; position-based step naturally slows ticks as fling decelerates
                val speedPxPerSec = abs(dy) / (dtMs / 1000f)
                val velocityFactor = ((speedPxPerSec - 220f) / 3_600f).coerceIn(0f, 1f)

                accumulatedPx += abs(dy)
                if (accumulatedPx >= scrollDetentStepPx) {
                    accumulatedPx %= scrollDetentStepPx
                    haptics.scrollTick(velocityFactor = velocityFactor)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                accumulatedPx = 0f
                lastDirection = 0f
                userInitiatedScroll = false
                return Velocity.Zero
            }
        }
    }
    var draft by remember(roomData.summary.roomId) { mutableStateOf("") }
    var pendingAttachment by remember(roomData.summary.roomId) { mutableStateOf<PendingComposerAttachment?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var actionTargetMessage by remember { mutableStateOf<TimelineMessage?>(null) }
    var selectedGalleryEventId by remember { mutableStateOf<String?>(null) }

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
        // Edge-to-edge Timeline scrolling underneath both floating pills
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            reverseLayout = true,
            contentPadding = PaddingValues(
                start = SecuexSpacing.md,
                end = SecuexSpacing.md,
                top = statusBarTop + 88.dp,
                bottom = navBarBottom + 96.dp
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
                        onSwipeReply = { onSetReply(msg) },
                        onReactionTap = { emoji ->
                            haptics.reaction()
                            onToggleReaction(msg, emoji)
                        },
                        onRetry = { onRetryMessage(msg) },
                        onImageClick = {
                            selectedGalleryEventId = msg.localTxnId ?: msg.eventId
                        },
                        onFileClick = { onDownloadFile(msg) }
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
                            FilledTonalButton(onClick = onLoadOlder) {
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
                        IconButton(onClick = onBack) {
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
                            .clickable(onClick = onOpenRoomInfo)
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
                    IconButton(onClick = onOpenRoomInfo) {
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
                                draft = ""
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

            // Floating Pill Composer
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    Surface(
                        onClick = {
                            val opening = !showAttachMenu
                            haptics.attachToggle(opening)
                            showAttachMenu = opening
                        },
                        enabled = !isUploadingMedia,
                        shape = MaterialShapes.Cookie4Sided.toShape(),
                        color = attachBg,
                        contentColor = attachFg,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .padding(start = 2.dp, bottom = 1.dp)
                            .size(42.dp)
                            .scale(attachScale)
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

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp, max = 140.dp)
                            .padding(vertical = 9.dp, horizontal = 4.dp),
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
                    val sendScale by animateFloatAsState(
                        targetValue = if (canSend) 1f else 0.9f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "sendBtnScale"
                    )
                    val sendBg by animateColorAsState(
                        targetValue = if (canSend) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        label = "sendBtnColor"
                    )
                    val sendFg by animateColorAsState(
                        targetValue = if (canSend) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        label = "sendBtnFg"
                    )

                    FilledIconButton(
                        onClick = {
                            haptics.messageSent()
                            val chosen = pendingAttachment
                            val editTarget = editingMessage
                            val toSend = draft
                            draft = ""
                            pendingAttachment = null
                            if (editTarget != null) {
                                onEditMessage(editTarget, toSend)
                            } else if (chosen != null) {
                                val caption = toSend.takeIf { it.isNotBlank() }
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
                        enabled = canSend,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = sendBg,
                            contentColor = sendFg,
                            disabledContainerColor = sendBg,
                            disabledContentColor = sendFg
                        ),
                        modifier = Modifier.scale(sendScale)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send"
                        )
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
                // M3E Floating Reaction Pill
                val activeQuickReactions = quickReactions.ifEmpty { DEFAULT_QUICK_REACTIONS }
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
                    if (activeQuickReactions.size <= 6) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            activeQuickReactions.forEach { renderReactionButton(it) }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            activeQuickReactions.forEach { renderReactionButton(it) }
                        }
                    }
                }

                // Target message context snippet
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
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    onSwipeReply: () -> Unit,
    onReactionTap: (String) -> Unit,
    onRetry: () -> Unit,
    onImageClick: () -> Unit,
    onFileClick: () -> Unit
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
                            } else {
                                onLongClick()
                            }
                        },
                        onLongClick = onLongClick
                    )
            ) {
                val isCompactShortText = !hasImage &&
                    message.msgType == "m.text" &&
                    message.replyToEventId == null &&
                    message.body.length <= 24 &&
                    !message.body.contains('\n')

                Column(
                    modifier = Modifier.padding(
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
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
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
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                )
                                Column {
                                    Text(
                                        text = message.replyToSenderName ?: stringResource(R.string.timeline_quoted_message),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = message.replyToBody ?: stringResource(R.string.timeline_original_event),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    } else if (!hasImage && (message.msgType == "m.file" || message.msgType == "m.video" || message.msgType == "m.audio")) {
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
                        MessageMetadataFooter(
                            message = message,
                            isMine = isMine,
                            textColor = textColor,
                            modifier = Modifier.align(Alignment.End)
                        )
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
                }
            }

            // Reaction pills
            if (message.reactions.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    message.reactions.forEach { reaction ->
                        Surface(
                            onClick = { onReactionTap(reaction.emoji) },
                            shape = CircleShape,
                            color = if (reaction.reactedByMe) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(text = reaction.emoji, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = reaction.count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (reaction.reactedByMe) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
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
