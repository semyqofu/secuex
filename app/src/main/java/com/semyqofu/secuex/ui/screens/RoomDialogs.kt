package com.semyqofu.secuex.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.R
import com.semyqofu.secuex.matrix.RoomStateData
import com.semyqofu.secuex.ui.components.AvatarShapeKind
import com.semyqofu.secuex.ui.components.SecuexAvatar
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.theme.SecuexSpacing

private enum class NewChatMode(@StringRes val labelRes: Int) {
    DIRECT(R.string.new_chat_mode_direct),
    CREATE_ROOM(R.string.new_chat_mode_create),
    JOIN(R.string.new_chat_mode_join)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun NewChatBottomSheet(
    onDismiss: () -> Unit,
    onCreateRoom: (name: String?, topic: String?, isDirect: Boolean, inviteUserId: String?, enableEncryption: Boolean) -> Unit,
    onJoinRoom: (roomIdOrAlias: String) -> Unit
) {
    var mode by remember { mutableStateOf(NewChatMode.DIRECT) }
    var targetInput by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var roomTopic by remember { mutableStateOf("") }
    var enableEncryption by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = SecuexSpacing.lg)
                .padding(bottom = SecuexSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Text(
                text = stringResource(R.string.new_chat_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NewChatMode.entries.forEach { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = {
                            mode = item
                            targetInput = ""
                        },
                        label = {
                            Text(
                                text = stringResource(item.labelRes),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }

            when (mode) {
                NewChatMode.DIRECT -> {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        label = { Text(stringResource(R.string.new_chat_user_id_label)) },
                        placeholder = { Text(stringResource(R.string.new_chat_user_id_hint)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EncryptionToggleRow(
                        checked = enableEncryption,
                        onCheckedChange = { enableEncryption = it }
                    )
                    Button(
                        onClick = {
                            onCreateRoom(null, null, true, targetInput.trim(), enableEncryption)
                            onDismiss()
                        },
                        enabled = targetInput.isNotBlank(),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.new_chat_start_dm))
                    }
                }
                NewChatMode.CREATE_ROOM -> {
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it },
                        label = { Text(stringResource(R.string.new_chat_room_name)) },
                        placeholder = { Text(stringResource(R.string.new_chat_room_name_hint)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomTopic,
                        onValueChange = { roomTopic = it },
                        label = { Text(stringResource(R.string.new_chat_topic)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EncryptionToggleRow(
                        checked = enableEncryption,
                        onCheckedChange = { enableEncryption = it }
                    )
                    Button(
                        onClick = {
                            onCreateRoom(roomName.trim(), roomTopic.trim().ifBlank { null }, false, null, enableEncryption)
                            onDismiss()
                        },
                        enabled = roomName.isNotBlank(),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.new_chat_create_btn))
                    }
                }
                NewChatMode.JOIN -> {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        label = { Text(stringResource(R.string.new_chat_alias_label)) },
                        placeholder = { Text(stringResource(R.string.new_chat_alias_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onJoinRoom(targetInput.trim())
                            onDismiss()
                        },
                        enabled = targetInput.isNotBlank(),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.new_chat_join_btn))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun RoomDetailsBottomSheet(
    roomData: RoomStateData,
    homeserverUrl: String,
    localRoomAvatarPath: String?,
    localRoomName: String? = null,
    onChangeRoomAvatar: (Uri, Boolean) -> Unit,
    onClearLocalRoomAvatar: () -> Unit,
    onRenameRoom: (String, Boolean) -> Unit = { _, _ -> },
    onClearLocalRoomName: () -> Unit = {},
    onEnableEncryption: () -> Unit,
    onDismiss: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val summary = roomData.summary
    val haptics = LocalSecuexHaptics.current
    val members = remember(roomData.members) {
        roomData.members.values.sortedBy { it.displayName.lowercase() }
    }
    var pickLocalOnly by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val roomAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onChangeRoomAvatar(uri, pickLocalOnly)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SecuexSpacing.lg)
                .padding(bottom = SecuexSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clickable {
                            pickLocalOnly = summary.isDirect
                            roomAvatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                ) {
                    SecuexAvatar(
                        name = summary.name,
                        seedKey = summary.roomId,
                        mxcUrl = summary.avatarMxc,
                        homeserverUrl = homeserverUrl,
                        localAvatarPath = localRoomAvatarPath,
                        size = 64.dp,
                        shapeKind = if (summary.isDirect) AvatarShapeKind.CIRCLE else AvatarShapeKind.COOKIE,
                        showEncryptedBadge = summary.isEncrypted
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = stringResource(R.string.room_set_avatar),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (localRoomName != null) {
                        Text(
                            text = stringResource(R.string.room_local_name_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = summary.canonicalAlias ?: summary.roomId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.room_rename_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
            ) {
                FilledTonalButton(
                    onClick = {
                        pickLocalOnly = summary.isDirect
                        roomAvatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (summary.isDirect) R.string.room_set_local_avatar else R.string.room_set_avatar
                        )
                    )
                }

                if (!summary.isDirect) {
                    OutlinedButton(
                        onClick = {
                            pickLocalOnly = true
                            roomAvatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(stringResource(R.string.room_local_only))
                    }
                }
            }

            if (localRoomAvatarPath != null) {
                OutlinedButton(
                    onClick = onClearLocalRoomAvatar,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.room_reset_local_avatar))
                }
            }

            if (localRoomName != null) {
                OutlinedButton(
                    onClick = onClearLocalRoomName,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.room_reset_local_name))
                }
            }

            if (!summary.topic.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = summary.topic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(SecuexSpacing.sm)
                    )
                }
            }

            if (summary.isEncrypted) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(SecuexSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.e2ee_room_active),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onEnableEncryption,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.room_enable_e2ee))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = stringResource(R.string.room_members_header, members.size.coerceAtLeast(summary.memberCount)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
            ) {
                items(members, key = { it.userId }) { member ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SecuexAvatar(
                            name = member.displayName,
                            seedKey = member.userId,
                            mxcUrl = member.avatarMxc,
                            homeserverUrl = homeserverUrl,
                            size = 36.dp,
                            shapeKind = AvatarShapeKind.CIRCLE
                        )
                        Column {
                            Text(
                                text = member.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = member.userId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(SecuexSpacing.xxs))

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onLeaveRoom()
                },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.room_leave))
            }
        }
    }

    if (showRenameDialog) {
        var nameDraft by remember(summary.name) { mutableStateOf(summary.name) }
        var localOnly by remember(summary.roomId) { mutableStateOf(summary.isDirect) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.room_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text(stringResource(R.string.room_rename_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = localOnly,
                            onClick = {
                                haptics.tick()
                                localOnly = true
                            },
                            label = { Text(stringResource(R.string.room_rename_scope_local)) }
                        )
                        if (!summary.isDirect) {
                            FilterChip(
                                selected = !localOnly,
                                onClick = {
                                    haptics.tick()
                                    localOnly = false
                                },
                                label = { Text(stringResource(R.string.room_rename_scope_global)) }
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            if (localOnly) R.string.room_rename_hint_local else R.string.room_rename_hint_global
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        onRenameRoom(nameDraft.trim(), localOnly)
                        showRenameDialog = false
                    },
                    enabled = nameDraft.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun EncryptionToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.new_chat_e2ee_toggle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
