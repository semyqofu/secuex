package com.semyqofu.secuex.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.semyqofu.secuex.R
import com.semyqofu.secuex.matrix.MxcUrlResolver
import com.semyqofu.secuex.matrix.SyncStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class AvatarShapeKind {
    CIRCLE,
    COOKIE,
    CLOVER,
    SQUIRCLE
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SecuexAvatar(
    name: String,
    seedKey: String,
    mxcUrl: String?,
    homeserverUrl: String?,
    localAvatarPath: String? = null,
    size: Dp = 48.dp,
    shapeKind: AvatarShapeKind = AvatarShapeKind.SQUIRCLE,
    showEncryptedBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape: Shape = when (shapeKind) {
        AvatarShapeKind.CIRCLE -> CircleShape
        AvatarShapeKind.COOKIE -> MaterialShapes.Cookie9Sided.toShape()
        AvatarShapeKind.CLOVER -> MaterialShapes.Clover4Leaf.toShape()
        AvatarShapeKind.SQUIRCLE -> MaterialTheme.shapes.large
    }

    val (bgColor, fgColor) = rememberAvatarPalette(seedKey)
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val imageModel: Any? = when {
        !localAvatarPath.isNullOrBlank() -> File(localAvatarPath)
        mxcUrl != null && homeserverUrl != null -> MxcUrlResolver.toThumbnailUrl(mxcUrl, homeserverUrl)
        else -> null
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = fgColor
            )
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showEncryptedBadge) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Encrypted",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SyncStatusPill(
    status: SyncStatus,
    isDemo: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = when (status) {
            is SyncStatus.Error -> MaterialTheme.colorScheme.errorContainer
            SyncStatus.Syncing -> MaterialTheme.colorScheme.primaryContainer
            SyncStatus.Live -> MaterialTheme.colorScheme.secondaryContainer
            SyncStatus.Idle -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "syncPillColor"
    )
    val contentColor = when (status) {
        is SyncStatus.Error -> MaterialTheme.colorScheme.onErrorContainer
        SyncStatus.Syncing -> MaterialTheme.colorScheme.onPrimaryContainer
        SyncStatus.Live -> MaterialTheme.colorScheme.onSecondaryContainer
        SyncStatus.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = { if (status is SyncStatus.Error) onRetry() },
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (status) {
                SyncStatus.Syncing -> {
                    LoadingIndicator(
                        modifier = Modifier.size(14.dp),
                        color = contentColor
                    )
                    Text(
                        text = stringResource(R.string.sync_syncing),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor
                    )
                }
                SyncStatus.Live -> {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = stringResource(if (isDemo) R.string.sync_demo else R.string.sync_live),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor
                    )
                }
                is SyncStatus.Error -> {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Text(
                        text = stringResource(R.string.sync_retry),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor
                    )
                }
                SyncStatus.Idle -> {
                    Text(
                        text = stringResource(R.string.sync_idle),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor
                    )
                }
            }
        }
    }
}

@Composable
fun rememberAvatarPalette(seed: String): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val index = abs(seed.hashCode()) % 4
    return when (index) {
        0 -> scheme.primaryContainer to scheme.onPrimaryContainer
        1 -> scheme.secondaryContainer to scheme.onSecondaryContainer
        2 -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.surfaceContainerHighest to scheme.primary
    }
}

@Composable
fun senderAccentColor(senderId: String): Color {
    val scheme = MaterialTheme.colorScheme
    val index = abs(senderId.hashCode()) % 4
    return when (index) {
        0 -> scheme.primary
        1 -> scheme.tertiary
        2 -> scheme.secondary
        else -> scheme.primary
    }
}

@Composable
fun formatRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val calNow = Calendar.getInstance()
    val calThen = Calendar.getInstance().apply { timeInMillis = timestamp }
    return if (
        calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
        calNow.get(Calendar.DAY_OF_YEAR) == calThen.get(Calendar.DAY_OF_YEAR)
    ) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    } else if (
        calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
        calNow.get(Calendar.DAY_OF_YEAR) - calThen.get(Calendar.DAY_OF_YEAR) == 1
    ) {
        stringResource(R.string.time_yesterday)
    } else {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

fun formatMessageTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@Composable
fun formatDateDivider(timestamp: Long): String {
    val calNow = Calendar.getInstance()
    val calThen = Calendar.getInstance().apply { timeInMillis = timestamp }
    return when {
        calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calThen.get(Calendar.DAY_OF_YEAR) -> stringResource(R.string.time_today)
        calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) - calThen.get(Calendar.DAY_OF_YEAR) == 1 -> stringResource(R.string.time_yesterday)
        else -> SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
