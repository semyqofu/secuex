package com.semyqofu.secuex.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.R
import com.semyqofu.secuex.asr.AsrHelperModel
import com.semyqofu.secuex.asr.AsrLanguagePack
import com.semyqofu.secuex.asr.AsrModelStorageState
import com.semyqofu.secuex.asr.ModelDownloadProgress
import com.semyqofu.secuex.asr.TINYASR_LANGUAGE_PACKS
import com.semyqofu.secuex.asr.TINYASR_LID_MODEL
import com.semyqofu.secuex.asr.TINYASR_PARA_MODEL
import com.semyqofu.secuex.asr.formatModelSizeMb
import com.semyqofu.secuex.asr.languageDisplayName
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import java.util.Locale

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun AsrLanguagePacksBottomSheet(
    modelState: AsrModelStorageState,
    isNativeAvailable: Boolean,
    promptMissing: Boolean,
    currentLocale: Locale,
    onDownloadPack: (AsrLanguagePack) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeletePack: (AsrLanguagePack) -> Unit,
    onDownloadHelper: (AsrHelperModel) -> Unit,
    onDeleteHelper: (AsrHelperModel) -> Unit,
    onDismissError: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalSecuexHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val recommended = remember(currentLocale.language) {
        val lang = currentLocale.language.lowercase(Locale.ROOT)
        val matched = TINYASR_LANGUAGE_PACKS.filter { pack ->
            pack.languages.any { it.lowercase(Locale.ROOT).substringBefore('-') == lang }
        }
        val enRuUk = TINYASR_LANGUAGE_PACKS.firstOrNull { it.id == "en-ru-uk" }
        buildList {
            addAll(matched)
            if (enRuUk != null && enRuUk !in this) add(enRuUk)
        }.take(3)
    }

    val filteredPacks = remember(query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            TINYASR_LANGUAGE_PACKS
        } else {
            TINYASR_LANGUAGE_PACKS.filter { pack ->
                pack.id.lowercase(Locale.ROOT).contains(q) ||
                    pack.displayTitle.lowercase(Locale.ROOT).contains(q) ||
                    pack.languages.any { code ->
                        code.lowercase(Locale.ROOT).contains(q) ||
                            languageDisplayName(code).lowercase(Locale.ROOT).contains(q)
                    }
            }
        }
    }

    val downloadedPacks = remember(modelState.downloadedPackIds, filteredPacks) {
        filteredPacks.filter { it.id in modelState.downloadedPackIds }
    }
    val recommendedAvailable = remember(recommended, modelState.downloadedPackIds, query) {
        if (query.isNotBlank()) emptyList()
        else recommended.filter { it.id !in modelState.downloadedPackIds }
    }
    val otherAvailable = remember(filteredPacks, modelState.downloadedPackIds, recommendedAvailable) {
        val recIds = recommendedAvailable.map { it.id }.toSet()
        filteredPacks.filter { it.id !in modelState.downloadedPackIds && it.id !in recIds }
    }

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
                .padding(horizontal = SecuexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = null,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.asr_sheet_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = if (modelState.totalDiskBytes > 0L) {
                            stringResource(R.string.asr_storage_used, formatModelSizeMb(modelState.totalDiskBytes))
                        } else {
                            stringResource(R.string.asr_storage_none)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (promptMissing) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.asr_prompt_download_needed),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (!isNativeAvailable) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.asr_native_missing_short),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            modelState.lastError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.asr_search_packs_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.rooms_clear_search))
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (downloadedPacks.isNotEmpty()) {
                    item(key = "header_downloaded") {
                        SheetSectionHeader(stringResource(R.string.asr_section_downloaded))
                    }
                    itemsIndexed(downloadedPacks, key = { _, p -> "dl_${p.id}" }) { idx, pack ->
                        AsrPackRow(
                            pack = pack,
                            shape = groupedPackShape(idx, downloadedPacks.size),
                            isDownloaded = true,
                            downloadProgress = modelState.activeDownloads[pack.id],
                            onDownload = {
                                haptics.click()
                                onDownloadPack(pack)
                            },
                            onCancel = {
                                haptics.tick()
                                onCancelDownload(pack.id)
                            },
                            onDelete = {
                                haptics.click()
                                onDeletePack(pack)
                            }
                        )
                    }
                }

                if (query.isBlank()) {
                    item(key = "header_helpers") {
                        SheetSectionHeader(stringResource(R.string.asr_section_addons))
                    }
                    item(key = "helper_lid") {
                        AsrHelperRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.asr_helper_lid_title),
                            subtitle = stringResource(R.string.asr_helper_lid_subtitle),
                            sizeLabel = formatModelSizeMb(TINYASR_LID_MODEL.compressedBytes),
                            shape = groupedPackShape(0, 2),
                            isDownloaded = modelState.hasLidModel,
                            downloadProgress = modelState.activeDownloads[TINYASR_LID_MODEL.id],
                            onDownload = {
                                haptics.click()
                                onDownloadHelper(TINYASR_LID_MODEL)
                            },
                            onCancel = {
                                haptics.tick()
                                onCancelDownload(TINYASR_LID_MODEL.id)
                            },
                            onDelete = {
                                haptics.click()
                                onDeleteHelper(TINYASR_LID_MODEL)
                            }
                        )
                    }
                    item(key = "helper_para") {
                        AsrHelperRow(
                            icon = Icons.Rounded.FormatAlignLeft,
                            title = stringResource(R.string.asr_helper_para_title),
                            subtitle = stringResource(R.string.asr_helper_para_subtitle),
                            sizeLabel = formatModelSizeMb(TINYASR_PARA_MODEL.compressedBytes),
                            shape = groupedPackShape(1, 2),
                            isDownloaded = modelState.hasParaModel,
                            downloadProgress = modelState.activeDownloads[TINYASR_PARA_MODEL.id],
                            onDownload = {
                                haptics.click()
                                onDownloadHelper(TINYASR_PARA_MODEL)
                            },
                            onCancel = {
                                haptics.tick()
                                onCancelDownload(TINYASR_PARA_MODEL.id)
                            },
                            onDelete = {
                                haptics.click()
                                onDeleteHelper(TINYASR_PARA_MODEL)
                            }
                        )
                    }
                }

                if (recommendedAvailable.isNotEmpty()) {
                    item(key = "header_recommended") {
                        SheetSectionHeader(stringResource(R.string.asr_section_recommended))
                    }
                    itemsIndexed(recommendedAvailable, key = { _, p -> "rec_${p.id}" }) { idx, pack ->
                        AsrPackRow(
                            pack = pack,
                            shape = groupedPackShape(idx, recommendedAvailable.size),
                            isDownloaded = false,
                            downloadProgress = modelState.activeDownloads[pack.id],
                            onDownload = {
                                haptics.click()
                                onDownloadPack(pack)
                            },
                            onCancel = {
                                haptics.tick()
                                onCancelDownload(pack.id)
                            },
                            onDelete = {}
                        )
                    }
                }

                if (otherAvailable.isNotEmpty()) {
                    item(key = "header_all") {
                        SheetSectionHeader(stringResource(R.string.asr_section_all_packs))
                    }
                    itemsIndexed(otherAvailable, key = { _, p -> "all_${p.id}" }) { idx, pack ->
                        AsrPackRow(
                            pack = pack,
                            shape = groupedPackShape(idx, otherAvailable.size),
                            isDownloaded = false,
                            downloadProgress = modelState.activeDownloads[pack.id],
                            onDownload = {
                                haptics.click()
                                onDownloadPack(pack)
                            },
                            onCancel = {
                                haptics.tick()
                                onCancelDownload(pack.id)
                            },
                            onDelete = {}
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(SecuexSpacing.md))
                }
            }
        }
    }
}

@Composable
private fun SheetSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun AsrPackRow(
    pack: AsrLanguagePack,
    shape: Shape,
    isDownloaded: Boolean,
    downloadProgress: ModelDownloadProgress?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = shape,
        color = if (isDownloaded) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = if (isDownloaded) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                    color = if (isDownloaded) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (isDownloaded) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isDownloaded) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = pack.languages.firstOrNull()?.substringBefore('-')?.uppercase(Locale.ROOT) ?: "?",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pack.displayTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = formatModelSizeMb(pack.compressedBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = pack.languages.joinToString(", "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when {
                    downloadProgress != null -> {
                        IconButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_cancel)
                            )
                        }
                    }
                    isDownloaded -> {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.asr_delete_pack),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    else -> {
                        FilledTonalIconButton(
                            onClick = onDownload,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.asr_download_pack),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (downloadProgress != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearWavyProgressIndicator(
                        progress = { downloadProgress.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(downloadProgress.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AsrHelperRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    sizeLabel: String,
    shape: Shape,
    isDownloaded: Boolean,
    downloadProgress: ModelDownloadProgress?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = shape,
        color = if (isDownloaded) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = if (isDownloaded) MaterialShapes.Cookie9Sided.toShape() else RoundedCornerShape(12.dp),
                    color = if (isDownloaded) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (isDownloaded) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$subtitle • $sizeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when {
                    downloadProgress != null -> {
                        IconButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_cancel)
                            )
                        }
                    }
                    isDownloaded -> {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.asr_delete_pack),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    else -> {
                        FilledTonalIconButton(
                            onClick = onDownload,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.asr_download_pack),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
            if (downloadProgress != null) {
                LinearWavyProgressIndicator(
                    progress = { downloadProgress.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun groupedPackShape(index: Int, count: Int): Shape {
    if (count <= 1) return RoundedCornerShape(20.dp)
    return when (index) {
        0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }
}
