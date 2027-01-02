package com.semyqofu.secuex.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.MainUiState
import com.semyqofu.secuex.R
import com.semyqofu.secuex.RoomFilter
import com.semyqofu.secuex.matrix.MatrixRepository
import com.semyqofu.secuex.matrix.RoomMembership
import com.semyqofu.secuex.matrix.RoomSummary
import com.semyqofu.secuex.matrix.SyncStatus
import com.semyqofu.secuex.ui.components.AvatarShapeKind
import com.semyqofu.secuex.ui.components.SecuexAvatar
import com.semyqofu.secuex.ui.components.SyncStatusPill
import com.semyqofu.secuex.ui.components.formatRelativeTime
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.haptics.rememberScrollHapticConnection
import com.semyqofu.secuex.ui.theme.SecuexSpacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoomListScreen(
    state: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (RoomFilter) -> Unit,
    onSelectFolder: (String) -> Unit = {},
    onOpenRoom: (String) -> Unit,
    onAcceptInvite: (String) -> Unit,
    onDeclineInvite: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNewChat: () -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = state.session
    val haptics = LocalSecuexHaptics.current
    val scrollHapticConnection = rememberScrollHapticConnection(
        enabled = state.preferences.scrollHapticsEnabled,
        stepDp = state.preferences.scrollHapticStepDp
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    haptics.click()
                    onOpenNewChat()
                },
                icon = { Icon(Icons.Rounded.AddComment, contentDescription = null) },
                text = { Text(stringResource(R.string.rooms_new_chat)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.largeIncreased
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .statusBarsPadding()
        ) {
            // Brand Header above Search Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SecuexSpacing.md,
                        end = SecuexSpacing.md,
                        top = SecuexSpacing.xs,
                        bottom = SecuexSpacing.xxs
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                                contentDescription = null,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (state.unreadTotal > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.rooms_unread_count, state.unreadTotal),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Expressive Search Pill Header (Element X inspired)
            val searchFocusRequester = remember { FocusRequester() }
            var searchWasFocused by remember { mutableStateOf(false) }
            val searchPillInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs)
                    .height(56.dp)
                    .clickable(
                        interactionSource = searchPillInteraction,
                        indication = null
                    ) {
                        if (searchWasFocused) {
                            haptics.tick()
                        }
                        searchFocusRequester.requestFocus()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = SecuexSpacing.md, end = SecuexSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.rooms_search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused && !searchWasFocused) {
                                        haptics.tick()
                                    }
                                    searchWasFocused = focusState.isFocused
                                }
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            haptics.tick()
                            onSearchQueryChange("")
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.rooms_clear_search)
                            )
                        }
                    } else {
                        SyncStatusPill(
                            status = state.syncStatus,
                            isDemo = session?.isDemo == true,
                            onRetry = {
                                haptics.click()
                                onRetrySync()
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.click()
                                onOpenSettings()
                            }
                            .padding(2.dp)
                    ) {
                        SecuexAvatar(
                            name = session?.displayName ?: session?.userId ?: "U",
                            seedKey = session?.userId ?: "user",
                            mxcUrl = session?.avatarMxc,
                            homeserverUrl = session?.homeserverUrl,
                            localAvatarPath = state.localAvatars[MatrixRepository.SELF_AVATAR_KEY],
                            size = 38.dp,
                            shapeKind = AvatarShapeKind.COOKIE
                        )
                    }
                }
            }

            val visibleFilters = RoomFilter.entries
                .filter { it.name !in state.preferences.hiddenFilters }
                .ifEmpty { listOf(RoomFilter.ALL) }
            val customFolders = state.preferences.customFolders

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleFilters, key = { "filter_${it.name}" }) { filter ->
                    val count = when (filter) {
                        RoomFilter.UNREAD -> state.unreadTotal
                        RoomFilter.INVITES -> state.inviteTotal
                        else -> 0
                    }
                    ExpressiveCategoryPill(
                        label = stringResource(filter.labelRes),
                        icon = filterIcon(filter),
                        count = count,
                        selected = state.selectedFolderId == null && state.selectedFilter == filter,
                        onClick = {
                            haptics.tick()
                            onSelectFilter(filter)
                        }
                    )
                }
                items(customFolders, key = { "folder_${it.id}" }) { folder ->
                    val folderUnread = state.allRooms.count { room ->
                        room.roomId in folder.roomIds && (room.unreadCount > 0 || room.highlightCount > 0)
                    }
                    ExpressiveCategoryPill(
                        label = folder.name,
                        icon = folderIconForKey(folder.iconKey),
                        count = folderUnread,
                        selected = state.selectedFolderId == folder.id,
                        onClick = {
                            haptics.tick()
                            onSelectFolder(folder.id)
                        }
                    )
                }
            }

            AnimatedVisibility(visible = state.syncStatus == SyncStatus.Syncing) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SecuexSpacing.md, vertical = SecuexSpacing.xxs)
                )
            }

            if (state.rooms.isEmpty()) {
                val isFolderSelected = state.selectedFolderId != null && state.searchQuery.isBlank()
                EmptyRoomsPlaceholder(
                    isSearching = state.searchQuery.isNotBlank() ||
                        state.selectedFilter != RoomFilter.ALL ||
                        state.selectedFolderId != null,
                    isFolderEmpty = isFolderSelected,
                    onOpenNewChat = onOpenNewChat,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(scrollHapticConnection),
                    contentPadding = PaddingValues(
                        start = SecuexSpacing.md,
                        end = SecuexSpacing.md,
                        top = SecuexSpacing.xxs,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                ) {
                    items(
                        items = state.rooms,
                        key = { it.roomId }
                    ) { room ->
                        val itemMod = Modifier.animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        if (room.membership == RoomMembership.INVITE) {
                            InviteRoomCard(
                                room = room,
                                homeserverUrl = session?.homeserverUrl,
                                onAccept = {
                                    haptics.confirm()
                                    onAcceptInvite(room.roomId)
                                },
                                onDecline = {
                                    haptics.tick()
                                    onDeclineInvite(room.roomId)
                                },
                                modifier = itemMod
                            )
                        } else {
                            RoomCard(
                                room = room,
                                isSelected = room.roomId == state.selectedRoomId,
                                homeserverUrl = session?.homeserverUrl,
                                localAvatarPath = state.localAvatars[room.roomId],
                                draftText = state.roomDrafts[room.roomId],
                                onClick = {
                                    haptics.click()
                                    onOpenRoom(room.roomId)
                                },
                                modifier = itemMod
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomCard(
    room: RoomSummary,
    isSelected: Boolean,
    homeserverUrl: String?,
    localAvatarPath: String?,
    draftText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.secondaryContainer
            room.unreadCount > 0 -> MaterialTheme.colorScheme.surfaceContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "roomCardContainerColor"
    )

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SecuexSpacing.sm, vertical = SecuexSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            SecuexAvatar(
                name = room.name,
                seedKey = room.roomId,
                mxcUrl = room.avatarMxc,
                homeserverUrl = homeserverUrl,
                localAvatarPath = localAvatarPath,
                size = 52.dp,
                shapeKind = if (room.isDirect) AvatarShapeKind.CIRCLE else AvatarShapeKind.SQUIRCLE,
                showEncryptedBadge = room.isEncrypted
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (room.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(SecuexSpacing.xs))
                    Text(
                        text = formatRelativeTime(room.lastEventTimestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (room.unreadCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val cleanDraft = draftText?.trim()?.replace('\n', ' ').orEmpty()
                    val showDraft = room.typingUserIds.isEmpty() && cleanDraft.isNotEmpty()
                    val previewText = when {
                        room.typingUserIds.isNotEmpty() -> stringResource(R.string.rooms_typing)
                        showDraft -> "${stringResource(R.string.rooms_draft_prefix)} $cleanDraft"
                        !room.isDirect && !room.lastMessageSender.isNullOrBlank() && room.lastMessagePreview.isNotBlank() ->
                            "${room.lastMessageSender}: ${room.lastMessagePreview}"
                        room.lastMessagePreview.isNotBlank() -> room.lastMessagePreview
                        else -> room.canonicalAlias ?: stringResource(R.string.rooms_empty_preview)
                    }
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            room.typingUserIds.isNotEmpty() -> MaterialTheme.colorScheme.primary
                            showDraft -> MaterialTheme.colorScheme.error
                            room.unreadCount > 0 -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (room.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(SecuexSpacing.xs))
                        val badgeColor = if (room.highlightCount > 0) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        val badgeTextColor = if (room.highlightCount > 0) {
                            MaterialTheme.colorScheme.onTertiary
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(badgeColor)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (room.unreadCount > 99) "99+" else room.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InviteRoomCard(
    room: RoomSummary,
    homeserverUrl: String?,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(SecuexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
            ) {
                SecuexAvatar(
                    name = room.name,
                    seedKey = room.roomId,
                    mxcUrl = room.avatarMxc,
                    homeserverUrl = homeserverUrl,
                    size = 48.dp,
                    shapeKind = AvatarShapeKind.CLOVER
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = room.lastMessagePreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.invite_decline))
                }
                Button(
                    onClick = onAccept,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.invite_accept))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyRoomsPlaceholder(
    isSearching: Boolean,
    isFolderEmpty: Boolean = false,
    onOpenNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(SecuexSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFolderEmpty) Icons.Rounded.Folder else Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = stringResource(
                    when {
                        isFolderEmpty -> R.string.rooms_empty_folder
                        isSearching -> R.string.rooms_empty_filtered_title
                        else -> R.string.rooms_empty_title
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    when {
                        isFolderEmpty -> R.string.rooms_empty_folder_hint
                        isSearching -> R.string.rooms_empty_filtered_subtitle
                        else -> R.string.rooms_empty_subtitle
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isSearching) {
                Button(onClick = onOpenNewChat, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.rooms_empty_cta))
                }
            }
        }
    }
}

val FOLDER_ICON_KEYS = listOf("folder", "work", "star", "favorite", "group", "code", "school", "bookmark")

fun folderIconForKey(iconKey: String): ImageVector = when (iconKey) {
    "work" -> Icons.Rounded.WorkOutline
    "star" -> Icons.Rounded.Star
    "favorite" -> Icons.Rounded.Favorite
    "group" -> Icons.Rounded.Groups
    "code" -> Icons.Rounded.Code
    "school" -> Icons.Rounded.School
    "bookmark" -> Icons.Rounded.Bookmark
    else -> Icons.Rounded.Folder
}

private fun filterIcon(filter: RoomFilter): ImageVector = when (filter) {
    RoomFilter.ALL -> Icons.Rounded.Forum
    RoomFilter.UNREAD -> Icons.Rounded.MarkChatUnread
    RoomFilter.PEOPLE -> Icons.Rounded.Person
    RoomFilter.ROOMS -> Icons.Rounded.Groups
    RoomFilter.INVITES -> Icons.Rounded.MailOutline
}

@Composable
private fun ExpressiveCategoryPill(
    label: String,
    icon: ImageVector,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 13.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "filterCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "filterBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "filterFg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (selected) 15.dp else 13.dp,
                vertical = 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                softWrap = false
            )
            if (count > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
