package com.semyqofu.secuex.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.semyqofu.secuex.MainUiState
import com.semyqofu.secuex.R
import com.semyqofu.secuex.RoomFilter
import com.semyqofu.secuex.asr.AsrModelStorageState
import com.semyqofu.secuex.asr.TINYASR_LANGUAGE_PACKS
import com.semyqofu.secuex.asr.formatModelSizeMb
import com.semyqofu.secuex.asr.languageDisplayName
import com.semyqofu.secuex.matrix.CustomChatFolder
import com.semyqofu.secuex.matrix.DEFAULT_DOUBLE_TAP_REACTION
import com.semyqofu.secuex.matrix.DEFAULT_QUICK_REACTIONS
import com.semyqofu.secuex.matrix.MAX_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MIN_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MatrixRepository
import com.semyqofu.secuex.matrix.SyncStatus
import com.semyqofu.secuex.service.SecuexNotificationHelper
import com.semyqofu.secuex.ui.components.AvatarShapeKind
import com.semyqofu.secuex.ui.components.SecuexAvatar
import com.semyqofu.secuex.ui.haptics.HapticStrength
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.haptics.rememberScrollHapticConnection
import com.semyqofu.secuex.ui.theme.AccentPreset
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import com.semyqofu.secuex.ui.theme.ThemeMode
import java.text.BreakIterator
import kotlin.math.roundToInt

private enum class SettingsCategory(
    val titleRes: Int,
    val subtitleRes: Int
) {
    APPEARANCE(R.string.settings_cat_appearance, R.string.settings_cat_appearance_sub),
    CHATS(R.string.settings_cat_chats, R.string.settings_cat_chats_sub),
    NOTIFICATIONS_HAPTICS(R.string.settings_cat_notifications, R.string.settings_cat_notifications_sub),
    VOICE(R.string.settings_cat_voice, R.string.settings_cat_voice_sub),
    SECURITY_SYNC(R.string.settings_cat_security, R.string.settings_cat_security_sub)
}

private val REACTION_PRESETS = listOf(
    "👍", "❤️", "🔥", "😂", "🎉", "👀", "😮", "😢",
    "👏", "🙏", "💯", "🤔", "🥳", "😍", "🤯", "👌"
)

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onChangeAvatar: (Uri) -> Unit,
    onChangeDisplayName: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onLanguageChange: (String) -> Unit,
    onQuickReactionsChange: (List<String>) -> Unit,
    onResetQuickReactions: () -> Unit,
    onDoubleTapReactionChange: (String) -> Unit = {},
    onToggleFilterVisibility: (RoomFilter) -> Unit,
    onSaveFolder: (String?, String, String, List<String>) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit = {},
    onKeepOnlineChange: (Boolean) -> Unit = {},
    onHapticsEnabledChange: (Boolean) -> Unit = {},
    onScrollHapticsEnabledChange: (Boolean) -> Unit = {},
    onScrollHapticStepDpChange: (Int) -> Unit = {},
    onHapticStrengthChange: (HapticStrength) -> Unit = {},
    asrModelState: AsrModelStorageState = AsrModelStorageState(),
    isAsrNativeAvailable: Boolean = false,
    onOpenAsrPacks: () -> Unit = {},
    onAsrPreferredLanguageChange: (String) -> Unit = {},
    onAsrAutoDetectChange: (Boolean) -> Unit = {},
    onAsrParagraphsChange: (Boolean) -> Unit = {},
    onAsrBeamSizeChange: (Int) -> Unit = {},
    onRepublishE2eeKeys: () -> Unit,
    onRetrySync: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalSecuexHaptics.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val session = state.session
    val prefs = state.preferences
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scrollHapticConnection = rememberScrollHapticConnection(
        enabled = prefs.scrollHapticsEnabled,
        stepDp = prefs.scrollHapticStepDp
    )

    var selectedCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    var showEditNameDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }
    var showFolderEditor by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<CustomChatFolder?>(null) }
    var customEmojiInput by remember { mutableStateOf("") }
    var hasNotifPermission by remember {
        mutableStateOf(SecuexNotificationHelper.hasNotificationPermission(context))
    }
    var ignoringBatteryOpt by remember {
        mutableStateOf(SecuexNotificationHelper.isIgnoringBatteryOptimizations(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = SecuexNotificationHelper.hasNotificationPermission(context)
                ignoringBatteryOpt = SecuexNotificationHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) onNotificationsEnabledChange(true)
    }

    val activeLanguageTag = prefs.languageTag
    val currentQuickReactions = prefs.quickReactions.ifEmpty { DEFAULT_QUICK_REACTIONS }
    val currentDoubleTapReaction = prefs.doubleTapReaction.ifBlank { DEFAULT_DOUBLE_TAP_REACTION }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onChangeAvatar(uri)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        stringResource(selectedCategory?.titleRes ?: R.string.settings_title)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (selectedCategory != null) {
                                selectedCategory = null
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "settings_category_transition"
            ) { activeCategory ->
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .nestedScroll(scrollHapticConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SecuexSpacing.md)
            ) {
                AnimatedVisibility(visible = state.isUploadingMedia) {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (activeCategory == null) {
                // Account Hero Card with Avatar & Name Editing
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.md)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable(enabled = !state.isUploadingMedia) {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                SecuexAvatar(
                                    name = session?.displayName ?: session?.userId ?: "U",
                                    seedKey = session?.userId ?: "user",
                                    mxcUrl = session?.avatarMxc,
                                    homeserverUrl = session?.homeserverUrl,
                                    localAvatarPath = state.localAvatars[MatrixRepository.SELF_AVATAR_KEY],
                                    size = 68.dp,
                                    shapeKind = AvatarShapeKind.COOKIE
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = stringResource(R.string.settings_change_avatar),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = session?.displayName ?: stringResource(R.string.settings_matrix_user),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { showEditNameDialog = true },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(R.string.settings_edit_name),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = session?.userId.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.settings_device_id, session?.deviceId.orEmpty()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !state.isUploadingMedia,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_change_avatar))
                        }
                    }
                }

                // M3E Grouped Settings Categories
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val categories = SettingsCategory.entries
                    categories.forEachIndexed { index, category ->
                        val shape = when {
                            categories.size == 1 -> MaterialTheme.shapes.extraLarge
                            index == 0 -> RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = 8.dp,
                                bottomEnd = 8.dp
                            )
                            index == categories.lastIndex -> RoundedCornerShape(
                                topStart = 8.dp,
                                topEnd = 8.dp,
                                bottomStart = 24.dp,
                                bottomEnd = 24.dp
                            )
                            else -> RoundedCornerShape(8.dp)
                        }
                        val icon = when (category) {
                            SettingsCategory.APPEARANCE -> Icons.Rounded.Palette
                            SettingsCategory.CHATS -> Icons.Rounded.EmojiEmotions
                            SettingsCategory.NOTIFICATIONS_HAPTICS -> Icons.Rounded.NotificationsActive
                            SettingsCategory.VOICE -> Icons.Rounded.Subtitles
                            SettingsCategory.SECURITY_SYNC -> Icons.Rounded.Lock
                        }
                        Surface(
                            onClick = {
                                haptics.click()
                                selectedCategory = category
                            },
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = SecuexSpacing.md, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(category.titleRes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(category.subtitleRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                } // end activeCategory == null (hub)

                if (activeCategory == SettingsCategory.APPEARANCE) {
                // M3E Appearance Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(stringResource(mode.labelRes)) }
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_dynamic_color),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_dynamic_color_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = prefs.dynamicColor,
                                    onCheckedChange = onDynamicColorChange
                                )
                            }
                        }

                        if (!prefs.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            Text(
                                text = stringResource(R.string.settings_expressive_accent),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                            ) {
                                AccentPreset.entries.forEach { preset ->
                                    val selected = prefs.accentPreset == preset
                                    val shape = MaterialShapes.SoftBurst.toShape()
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onAccentPresetChange(preset) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(shape)
                                                .background(preset.seedColor)
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(
                                                            width = 3.dp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            shape = shape
                                                        )
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = preset.title.substringBefore(' '),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Language Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_language),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)) {
                            val langOptions = listOf(
                                "" to R.string.lang_system,
                                "ru" to R.string.lang_ru,
                                "en" to R.string.lang_en
                            )
                            langOptions.forEach { (tag, labelRes) ->
                                val selected = if (tag.isEmpty()) {
                                    activeLanguageTag.isEmpty()
                                } else {
                                    activeLanguageTag.startsWith(tag, ignoreCase = true)
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.tick()
                                        onLanguageChange(tag)
                                    },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                    }
                }

                } // end APPEARANCE

                if (activeCategory == SettingsCategory.CHATS) {
                // Quick Reactions Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEmotions,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.settings_reactions_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (currentQuickReactions != DEFAULT_QUICK_REACTIONS) {
                                TextButton(onClick = onResetQuickReactions) {
                                    Text(stringResource(R.string.settings_reactions_reset))
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_reactions_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Active quick reaction strip preview
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                currentQuickReactions.forEach { emoji ->
                                    Surface(
                                        onClick = {
                                            if (currentQuickReactions.size > 1) {
                                                onQuickReactionsChange(currentQuickReactions - emoji)
                                            }
                                        },
                                        shape = MaterialShapes.Cookie9Sided.toShape(),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }

                        // Preset toggle palette
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            REACTION_PRESETS.forEach { emoji ->
                                val isSelected = emoji in currentQuickReactions
                                Surface(
                                    onClick = {
                                        val next = if (isSelected) {
                                            if (currentQuickReactions.size > 1) {
                                                currentQuickReactions - emoji
                                            } else {
                                                currentQuickReactions
                                            }
                                        } else if (currentQuickReactions.size < 8) {
                                            currentQuickReactions + emoji
                                        } else {
                                            currentQuickReactions.dropLast(1) + emoji
                                        }
                                        onQuickReactionsChange(next)
                                    },
                                    shape = if (isSelected) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }

                        // Add custom emoji row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customEmojiInput,
                                onValueChange = { customEmojiInput = it },
                                label = { Text(stringResource(R.string.settings_reactions_add_label)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f)
                            )
                            val candidateEmoji = remember(customEmojiInput) {
                                firstGraphemeOrNull(customEmojiInput)
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (candidateEmoji != null && candidateEmoji !in currentQuickReactions) {
                                        val next = if (currentQuickReactions.size < 8) {
                                            currentQuickReactions + candidateEmoji
                                        } else {
                                            currentQuickReactions.dropLast(1) + candidateEmoji
                                        }
                                        onQuickReactionsChange(next)
                                    }
                                    customEmojiInput = ""
                                },
                                enabled = candidateEmoji != null,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.settings_reactions_add_button))
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.settings_double_tap_reaction_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.settings_double_tap_reaction_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val doubleTapCandidates = remember(currentDoubleTapReaction, currentQuickReactions) {
                                (listOf(currentDoubleTapReaction) + currentQuickReactions).distinct()
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                doubleTapCandidates.forEach { emoji ->
                                    val selected = emoji == currentDoubleTapReaction
                                    Surface(
                                        shape = if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape)
                                            .clickable {
                                                haptics.tick()
                                                onDoubleTapReactionChange(emoji)
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Home Categories & Custom Folders Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_categories_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_categories_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val visibleBuiltInCount = RoomFilter.entries.count { it.name !in prefs.hiddenFilters }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoomFilter.entries.forEach { filter ->
                                val visible = filter.name !in prefs.hiddenFilters
                                FilterChip(
                                    selected = visible,
                                    onClick = {
                                        if (!visible || visibleBuiltInCount > 1) {
                                            onToggleFilterVisibility(filter)
                                        }
                                    },
                                    leadingIcon = if (visible) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text(stringResource(filter.labelRes)) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_folders_heading),
                                style = MaterialTheme.typography.titleSmall
                            )
                            FilledTonalButton(
                                onClick = {
                                    editingFolder = null
                                    showFolderEditor = true
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_folder_create))
                            }
                        }

                        if (prefs.customFolders.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_folders_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                prefs.customFolders.forEach { folder ->
                                    Surface(
                                        onClick = {
                                            editingFolder = folder
                                            showFolderEditor = true
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = MaterialShapes.Cookie9Sided.toShape(),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = folderIconForKey(folder.iconKey),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = folder.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.settings_folder_rooms_count,
                                                        folder.roomIds.size
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteFolder(folder.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.settings_folder_delete),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                } // end CHATS

                if (activeCategory == SettingsCategory.NOTIFICATIONS_HAPTICS) {
                // Notifications & Always-Online Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_notif_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_notif_enable),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = stringResource(R.string.settings_notif_enable_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = prefs.notificationsEnabled && hasNotifPermission,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onNotificationsEnabledChange(enabled)
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_always_online),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = stringResource(R.string.settings_always_online_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = prefs.keepOnlineInBackground,
                                onCheckedChange = {
                                    haptics.tick()
                                    onKeepOnlineChange(it)
                                }
                            )
                        }

                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            FilledTonalButton(
                                onClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_notif_grant))
                            }
                        }

                        if (!ignoringBatteryOpt) {
                            FilledTonalButton(
                                onClick = {
                                    val directIntent = Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching {
                                        context.startActivity(directIntent)
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                            )
                                        }
                                    }
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryChargingFull,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_battery_unrestrict))
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.settings_battery_ok),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Haptics Card (LRA / VibrationEffect.Composition)
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_haptics_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_haptics_enable),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = stringResource(R.string.settings_haptics_enable_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = prefs.hapticsEnabled,
                                onCheckedChange = { enabled ->
                                    onHapticsEnabledChange(enabled)
                                    if (enabled) {
                                        haptics.click(forcePlay = true)
                                    }
                                }
                            )
                        }

                        Text(
                            text = stringResource(
                                when {
                                    !haptics.hasHardwareVibrator -> R.string.settings_haptics_unavailable
                                    haptics.supportsRichPrimitives -> R.string.settings_haptics_rich_supported
                                    haptics.supportsHardwarePredefined -> R.string.settings_haptics_amp_supported
                                    else -> R.string.settings_haptics_standard_supported
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (haptics.supportsRichPrimitives || haptics.supportsHardwarePredefined) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )

                        AnimatedVisibility(visible = prefs.hapticsEnabled && haptics.hasHardwareVibrator) {
                            Column(verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.settings_haptics_scroll),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_haptics_scroll_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Switch(
                                        checked = prefs.scrollHapticsEnabled,
                                        onCheckedChange = { enabled ->
                                            onScrollHapticsEnabledChange(enabled)
                                            if (enabled) {
                                                haptics.scrollDecelPreview(forcePlay = true)
                                            }
                                        }
                                    )
                                }

                                AnimatedVisibility(visible = prefs.scrollHapticsEnabled) {
                                    val stepValue = prefs.scrollHapticStepDp.coerceIn(
                                        MIN_SCROLL_HAPTIC_STEP_DP,
                                        MAX_SCROLL_HAPTIC_STEP_DP
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = stringResource(R.string.settings_haptics_scroll_interval),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.settings_haptics_scroll_interval_value,
                                                    stepValue
                                                ),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = stepValue.toFloat(),
                                            onValueChange = { raw ->
                                                val snapped = ((raw / 16f).roundToInt() * 16)
                                                    .coerceIn(MIN_SCROLL_HAPTIC_STEP_DP, MAX_SCROLL_HAPTIC_STEP_DP)
                                                if (snapped != stepValue) {
                                                    onScrollHapticStepDpChange(snapped)
                                                    haptics.tick()
                                                }
                                            },
                                            valueRange = MIN_SCROLL_HAPTIC_STEP_DP.toFloat()..MAX_SCROLL_HAPTIC_STEP_DP.toFloat(),
                                            steps = 11,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = stringResource(R.string.settings_haptics_scroll_more_often),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = stringResource(R.string.settings_haptics_scroll_less_often),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_haptics_strength),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val strengthOptions = listOf(
                                        HapticStrength.SUBTLE to R.string.haptics_strength_subtle,
                                        HapticStrength.BALANCED to R.string.haptics_strength_balanced,
                                        HapticStrength.CRISP to R.string.haptics_strength_crisp
                                    )
                                    strengthOptions.forEach { (option, labelRes) ->
                                        FilterChip(
                                            selected = prefs.hapticStrength == option,
                                            onClick = {
                                                onHapticStrengthChange(option)
                                                haptics.click(forcePlay = true, overrideStrength = option)
                                            },
                                            label = { Text(stringResource(labelRes)) }
                                        )
                                    }
                                }

                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_haptics_test),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { haptics.tick(forcePlay = true) },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(stringResource(R.string.haptics_test_tick))
                                    }
                                    FilledTonalButton(
                                        onClick = { haptics.click(forcePlay = true) },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(stringResource(R.string.haptics_test_click))
                                    }
                                    FilledTonalButton(
                                        onClick = { haptics.swipeLatch(forcePlay = true) },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(stringResource(R.string.haptics_test_swipe))
                                    }
                                    FilledTonalButton(
                                        onClick = { haptics.confirm(forcePlay = true) },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(stringResource(R.string.haptics_test_confirm))
                                    }
                                    FilledTonalButton(
                                        onClick = { haptics.scrollDecelPreview(forcePlay = true) },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(stringResource(R.string.haptics_test_scroll))
                                    }
                                }
                            }
                        }
                    }
                }

                } // end NOTIFICATIONS_HAPTICS

                if (activeCategory == SettingsCategory.SECURITY_SYNC) {
                // E2EE Security Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.e2ee_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (state.e2eeStatus.initialized) {
                            Text(
                                text = "${stringResource(R.string.e2ee_fingerprint)}:\n${state.e2eeStatus.fingerprint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    R.string.e2ee_sessions_summary,
                                    state.e2eeStatus.megolmRoomKeyCount,
                                    state.e2eeStatus.backedUpRoomKeyCount
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (session?.isDemo != true) {
                            FilledTonalButton(
                                onClick = onRepublishE2eeKeys,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text(stringResource(R.string.e2ee_sync_keys))
                            }
                        }
                    }
                }

                } // end SECURITY_SYNC (E2EE)

                if (activeCategory == SettingsCategory.VOICE) {
                // Voice Transcription (TinyASR) M3E Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val downloadedPacks = TINYASR_LANGUAGE_PACKS.filter {
                        it.id in asrModelState.downloadedPackIds
                    }
                    val downloadedLangs = downloadedPacks.flatMap { it.languages }.distinct()
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Subtitles,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_asr_title),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (downloadedPacks.isNotEmpty() && isAsrNativeAvailable) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (downloadedPacks.isNotEmpty() && isAsrNativeAvailable) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ) {
                                Text(
                                    text = when {
                                        !isAsrNativeAvailable -> stringResource(R.string.asr_badge_not_built)
                                        downloadedPacks.isEmpty() -> stringResource(R.string.asr_badge_empty)
                                        else -> formatModelSizeMb(asrModelState.totalDiskBytes)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_asr_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (downloadedLangs.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_asr_default_lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = prefs.asrPreferredLanguage.isBlank(),
                                        onClick = {
                                            haptics.tick()
                                            onAsrPreferredLanguageChange("")
                                        },
                                        label = { Text(stringResource(R.string.asr_lang_auto)) }
                                    )
                                    downloadedLangs.forEach { code ->
                                        FilterChip(
                                            selected = prefs.asrPreferredLanguage.equals(code, ignoreCase = true),
                                            onClick = {
                                                haptics.tick()
                                                onAsrPreferredLanguageChange(code)
                                            },
                                            label = { Text(languageDisplayName(code)) }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_asr_autodetect),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (asrModelState.hasLidModel) {
                                        stringResource(R.string.settings_asr_autodetect_ready)
                                    } else {
                                        stringResource(R.string.settings_asr_autodetect_download)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.asrAutoDetect && asrModelState.hasLidModel,
                                onCheckedChange = { enabled ->
                                    haptics.tick()
                                    onAsrAutoDetectChange(enabled)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_asr_paragraphs),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (asrModelState.hasParaModel) {
                                        stringResource(R.string.settings_asr_paragraphs_ready)
                                    } else {
                                        stringResource(R.string.settings_asr_paragraphs_download)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.asrParagraphFormatting && asrModelState.hasParaModel,
                                onCheckedChange = { enabled ->
                                    haptics.tick()
                                    onAsrParagraphsChange(enabled)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_asr_fast_mode),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = stringResource(R.string.settings_asr_fast_mode_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.asrBeamSize <= 1,
                                onCheckedChange = { fast ->
                                    haptics.tick()
                                    onAsrBeamSizeChange(if (fast) 1 else 4)
                                }
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                haptics.click()
                                onOpenAsrPacks()
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (downloadedPacks.isEmpty()) {
                                    stringResource(R.string.settings_asr_download_packs)
                                } else {
                                    stringResource(R.string.settings_asr_manage_packs, downloadedPacks.size)
                                }
                            )
                        }
                    }
                }

                } // end VOICE

                if (activeCategory == SettingsCategory.SECURITY_SYNC) {
                // Sync Status Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_sync_engine),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        val statusText = when (val s = state.syncStatus) {
                            SyncStatus.Idle -> stringResource(R.string.settings_sync_idle)
                            SyncStatus.Syncing -> stringResource(R.string.settings_sync_progress)
                            SyncStatus.Live -> if (session?.isDemo == true) {
                                stringResource(R.string.settings_sync_demo)
                            } else {
                                stringResource(R.string.settings_sync_connected, session?.homeserverUrl.orEmpty())
                            }
                            is SyncStatus.Error -> stringResource(R.string.settings_sync_error, s.message)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.syncStatus is SyncStatus.Error) {
                            FilledTonalButton(
                                onClick = onRetrySync,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text(stringResource(R.string.settings_reconnect))
                            }
                        }
                    }
                }

                } // end SECURITY_SYNC (Sync)

                if (activeCategory == null) {
                // Sign Out
                FilledTonalButton(
                    onClick = onSignOut,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_sign_out))
                }
                }

                Spacer(Modifier.height(SecuexSpacing.lg))
            }
            }
        }
    }

    if (showEditNameDialog) {
        var nameDraft by remember(session?.displayName) {
            mutableStateOf(session?.displayName.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text(stringResource(R.string.settings_display_name_dialog)) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text(stringResource(R.string.settings_your_name)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onChangeDisplayName(nameDraft)
                        showEditNameDialog = false
                    },
                    enabled = nameDraft.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showFolderEditor) {
        FolderEditorBottomSheet(
            initialFolder = editingFolder,
            rooms = state.allRooms,
            homeserverUrl = session?.homeserverUrl,
            localAvatars = state.localAvatars,
            onDismiss = { showFolderEditor = false },
            onSave = { name, iconKey, roomIds ->
                onSaveFolder(editingFolder?.id, name, iconKey, roomIds)
                showFolderEditor = false
            },
            onDelete = editingFolder?.let { folder ->
                {
                    onDeleteFolder(folder.id)
                    showFolderEditor = false
                }
            }
        )
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
private fun FolderEditorBottomSheet(
    initialFolder: CustomChatFolder?,
    rooms: List<com.semyqofu.secuex.matrix.RoomSummary>,
    homeserverUrl: String?,
    localAvatars: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit,
    onDelete: (() -> Unit)?
) {
    var folderName by remember(initialFolder?.id) {
        mutableStateOf(initialFolder?.name.orEmpty())
    }
    var selectedIconKey by remember(initialFolder?.id) {
        mutableStateOf(initialFolder?.iconKey ?: "folder")
    }
    var selectedRoomIds by remember(initialFolder?.id) {
        mutableStateOf(initialFolder?.roomIds?.toSet().orEmpty())
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Text(
                text = stringResource(
                    if (initialFolder == null) R.string.settings_folder_create else R.string.settings_folder_edit
                ),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
            )

            OutlinedTextField(
                value = folderName,
                onValueChange = { folderName = it },
                label = { Text(stringResource(R.string.settings_folder_name_label)) },
                placeholder = { Text(stringResource(R.string.settings_folder_name_placeholder)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.settings_folder_icon_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FOLDER_ICON_KEYS.forEach { key ->
                    val isSelected = selectedIconKey == key
                    Surface(
                        onClick = { selectedIconKey = key },
                        shape = if (isSelected) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = folderIconForKey(key),
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_folder_rooms_label, selectedRoomIds.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rooms.forEach { room ->
                    val checked = room.roomId in selectedRoomIds
                    Surface(
                        onClick = {
                            selectedRoomIds = if (checked) {
                                selectedRoomIds - room.roomId
                            } else {
                                selectedRoomIds + room.roomId
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (checked) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecuexAvatar(
                                name = room.name,
                                seedKey = room.roomId,
                                mxcUrl = room.avatarMxc,
                                homeserverUrl = homeserverUrl,
                                localAvatarPath = localAvatars[room.roomId],
                                size = 34.dp,
                                shapeKind = AvatarShapeKind.SQUIRCLE
                            )
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedRoomIds = if (isChecked) {
                                        selectedRoomIds + room.roomId
                                    } else {
                                        selectedRoomIds - room.roomId
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = SecuexSpacing.xs, bottom = SecuexSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.settings_folder_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(folderName, selectedIconKey, selectedRoomIds.toList()) },
                    enabled = folderName.isNotBlank(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.settings_folder_save))
                }
            }
        }
    }
}

private fun firstGraphemeOrNull(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(trimmed)
    val end = iterator.next()
    return if (end == BreakIterator.DONE || end <= 0) {
        trimmed.take(2)
    } else {
        trimmed.substring(0, end)
    }
}
