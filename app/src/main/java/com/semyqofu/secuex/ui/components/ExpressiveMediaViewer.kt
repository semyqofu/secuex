package com.semyqofu.secuex.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.semyqofu.secuex.R
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

data class MediaGalleryItem(
    val id: String,
    val model: Any,
    val title: String,
    val senderName: String,
    val timestamp: Long
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMediaViewer(
    items: List<MediaGalleryItem>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    if (items.isEmpty()) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })

    var chromeVisible by remember { mutableStateOf(true) }
    var currentPageScale by remember { mutableFloatStateOf(1f) }
    var zoomToggleTrigger by remember { mutableIntStateOf(0) }
    val dismissOffsetY = remember { Animatable(0f) }

    val backdropAlpha by animateFloatAsState(
        targetValue = (1f - (abs(dismissOffsetY.value) / 700f)).coerceIn(0.25f, 1f),
        label = "viewerBackdropAlpha"
    )
    val dragScale = (1f - (abs(dismissOffsetY.value) / 2200f)).coerceIn(0.84f, 1f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f * backdropAlpha))
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentPageScale <= 1.02f,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, dismissOffsetY.value.roundToInt()) }
                    .graphicsLayer {
                        scaleX = dragScale
                        scaleY = dragScale
                    }
            ) { pageIndex ->
                val item = items[pageIndex]
                ZoomableGalleryPage(
                    item = item,
                    isActivePage = pageIndex == pagerState.currentPage,
                    zoomToggleTrigger = if (pageIndex == pagerState.currentPage) zoomToggleTrigger else 0,
                    onScaleChanged = { newScale ->
                        if (pageIndex == pagerState.currentPage) {
                            currentPageScale = newScale
                        }
                    },
                    onSingleTap = { chromeVisible = !chromeVisible },
                    onVerticalDrag = { deltaY ->
                        scope.launch {
                            dismissOffsetY.snapTo(dismissOffsetY.value + deltaY)
                        }
                    },
                    onVerticalDragEnd = {
                        scope.launch {
                            if (abs(dismissOffsetY.value) > 210f) {
                                onDismiss()
                            } else {
                                dismissOffsetY.animateTo(
                                    0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    }
                )
            }

            // Expressive Top Overlay Bar
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.sm)
            ) {
                val activeItem = items[pagerState.currentPage]
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeItem.senderName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatDateDivider(activeItem.timestamp)} • ${formatMessageTime(activeItem.timestamp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (items.size > 1) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1} / ${items.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom M3E HorizontalFloatingToolbar
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn() + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + slideInVertically { it / 2 },
                exit = fadeOut() + scaleOut(targetScale = 0.9f) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = SecuexSpacing.lg)
            ) {
                val activeItem = items[pagerState.currentPage]
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
                        toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                        toolbarContentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val saved = saveImageToGallery(context, activeItem)
                                onFeedbackMessage(
                                    context.getString(
                                        if (saved) R.string.viewer_saved_gallery else R.string.viewer_save_failed
                                    )
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.viewer_save_gallery))
                    }

                    IconButton(
                        onClick = {
                            scope.launch {
                                val ok = shareImage(context, activeItem)
                                if (!ok) onFeedbackMessage(context.getString(R.string.viewer_share_failed))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share))
                    }

                    IconButton(
                        onClick = { zoomToggleTrigger++ }
                    ) {
                        Icon(
                            imageVector = if (currentPageScale > 1.2f) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.viewer_toggle_zoom)
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZoomableGalleryPage(
    item: MediaGalleryItem,
    isActivePage: Boolean,
    zoomToggleTrigger: Int,
    onScaleChanged: (Float) -> Unit,
    onSingleTap: () -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit
) {
    val scale = remember(item.id) { Animatable(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(zoomToggleTrigger) {
        if (zoomToggleTrigger > 0 && isActivePage) {
            val target = if (scale.value > 1.25f) 1f else 2.5f
            if (target == 1f) offset = Offset.Zero
            onScaleChanged(target)
            scale.animateTo(
                target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && scale.value != 1f) {
            scale.snapTo(1f)
            offset = Offset.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        scope.launch {
                            val target = if (scale.value > 1.3f) 1f else 2.5f
                            if (target == 1f) offset = Offset.Zero
                            onScaleChanged(target)
                            scale.animateTo(
                                target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                )
            }
            .pointerInput(item.id, isActivePage) {
                if (!isActivePage) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 || scale.value > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (scale.value * zoomChange).coerceIn(1f, 4.5f)
                            if (zoomChange != 1f || scale.value > 1.02f) {
                                scope.launch { scale.snapTo(nextScale) }
                                onScaleChanged(nextScale)
                                if (nextScale > 1.02f) {
                                    val maxOffset = (nextScale - 1f) * 440f
                                    offset = Offset(
                                        x = (offset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                        y = (offset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                    )
                                    event.changes.forEach { it.consume() }
                                } else {
                                    offset = Offset.Zero
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .then(
                if (scale.value <= 1.02f) {
                    Modifier.pointerInput(item.id, "swipeDismiss") {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount -> onVerticalDrag(dragAmount) },
                            onDragEnd = { onVerticalDragEnd() },
                            onDragCancel = { onVerticalDragEnd() }
                        )
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = item.model,
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

private suspend fun loadBitmapFromModel(context: Context, model: Any): Bitmap? = withContext(Dispatchers.IO) {
    val request = ImageRequest.Builder(context)
        .data(model)
        .allowHardware(false)
        .build()
    val result = context.imageLoader.execute(request)
    if (result is SuccessResult) {
        (result.drawable as? BitmapDrawable)?.bitmap
    } else null
}

private suspend fun saveImageToGallery(context: Context, item: MediaGalleryItem): Boolean {
    val bitmap = loadBitmapFromModel(context, item.model) ?: return false
    return withContext(Dispatchers.IO) {
        runCatching {
            val filename = "Secuex_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Secuex")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }
}

private suspend fun shareImage(context: Context, item: MediaGalleryItem): Boolean {
    val bitmap = loadBitmapFromModel(context, item.model) ?: return false
    val uri = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val outFile = File(dir, "share_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    } ?: return false

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, context.getString(R.string.viewer_share_chooser))
    )
    return true
}
