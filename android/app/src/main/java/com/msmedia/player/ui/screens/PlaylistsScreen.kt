package com.msmedia.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.items
import com.msmedia.player.data.MediaRef
import com.msmedia.player.data.SmartPlaylistBuilder
import com.msmedia.player.data.SmartPlaylists
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.ActionTile
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.ConfirmDialog
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.InputDialog
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.accessibleClick
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaylistsScreen(
    vm: PlayerViewModel,
    state: PlayerUiState,
    innerPadding: PaddingValues
) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current

    var openedPlaylist by rememberSaveable { mutableStateOf<String?>(null) }
    var showSaveQueue by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var showClearQueue by remember { mutableStateOf(false) }

    val activePlaylistName = openedPlaylist?.takeIf { settings.namedPlaylists.containsKey(it) }
    BackHandler(enabled = activePlaylistName != null) { openedPlaylist = null }

    if (activePlaylistName != null) {
        val playlistItems = settings.namedPlaylists[activePlaylistName].orEmpty()
        ScreenList(innerPadding) {
            item {
                PageHeader(
                    title = activePlaylistName,
                    subtitle = itemsCountLabel(playlistItems.size),
                    icon = AppIcons.Queue,
                    onBack = { openedPlaylist = null }
                )
            }
            item {
                val stackPrimary = LocalDensity.current.fontScale >= 1.5f
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (stackPrimary) {
                        Button(
                            onClick = {
                                vm.playPlaylist(activePlaylistName, 0)
                                actions.requestTab(Tabs.PLAYER)
                            },
                            enabled = playlistItems.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str("play_playlist"))
                        }
                        OutlinedButton(
                            onClick = { actions.pickMediaForPlaylist(activePlaylistName) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(AppIcons.AddPlaylist, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str("add_files"))
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    vm.playPlaylist(activePlaylistName, 0)
                                    actions.requestTab(Tabs.PLAYER)
                                },
                                enabled = playlistItems.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(str("play_playlist"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { actions.pickMediaForPlaylist(activePlaylistName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(AppIcons.AddPlaylist, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(str("add_files"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { vm.addPlaylistToQueue(activePlaylistName) },
                            enabled = playlistItems.isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(str("add_to_queue")) }
                        TextButton(
                            onClick = { renameTarget = activePlaylistName },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(str("rename"))
                        }
                        TextButton(
                            onClick = { deleteTarget = activePlaylistName },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(str("delete"))
                        }
                    }
                }
            }
            if (playlistItems.isEmpty()) {
                item {
                    EmptyState(
                        icon = AppIcons.Queue,
                        title = str("playlist_empty"),
                        hint = str("open_files_desc"),
                        action = {
                            Button(
                                onClick = { actions.pickMediaForPlaylist(activePlaylistName) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("add_files"))
                            }
                        }
                    )
                }
            } else {
                items(playlistItems.size, key = { "pli_${activePlaylistName}_$it" }) { index ->
                    val ref = playlistItems[index]
                    SurfaceCard(
                        onClick = {
                            vm.playPlaylist(activePlaylistName, index)
                            actions.requestTab(Tabs.PLAYER)
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(24.dp)
                            )
                            Icon(
                                if (ref.mimeType.startsWith("video", ignoreCase = true)) AppIcons.Video else AppIcons.Headphones,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    ref.displayTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ref.durationMs > 0L) {
                                    Tag(TimeFormat.formatTime(ref.durationMs))
                                }
                            }
                            SmallIconButton(
                                icon = AppIcons.Trash,
                                description = "${str("remove")}: ${ref.displayTitle}",
                                onClick = { vm.removePlaylistItem(activePlaylistName, index) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        ScreenList(innerPadding) {
            item {
                PageHeader(
                    title = str("playlists"),
                    subtitle = str("current_queue"),
                    icon = AppIcons.Queue
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionTile(
                        icon = AppIcons.AddPlaylist,
                        title = str("import_m3u"),
                        subtitle = str("playlists"),
                        onClick = { actions.pickM3u() },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    ActionTile(
                        icon = AppIcons.File,
                        title = str("export_m3u"),
                        subtitle = str("queue"),
                        onClick = {
                            val name = state.current?.displayTitle
                                ?.substringBeforeLast('.')
                                ?.ifBlank { "M S Media Player" }
                                ?: "M S Media Player"
                            actions.exportM3u(name)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            item {
                SectionTitle(str("smart_playlists"))
            }
            item {
                Text(
                    str("smart_playlists_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SmartPlaylists.all.forEach { kind ->
                item(key = "smart_$kind") {
                    SmartPlaylistCard(
                        kind = kind,
                        count = SmartPlaylistBuilder.items(settings, kind).size,
                        onPlay = {
                            vm.playSmartPlaylist(kind)
                            actions.requestTab(Tabs.PLAYER)
                        },
                        onAddToQueue = { vm.addSmartPlaylistToQueue(kind) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(
                        text = str("current_queue"),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showSaveQueue = true },
                        enabled = state.queue.isNotEmpty(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(str("save_queue")) }
                }
            }

            if (state.queue.isEmpty()) {
                item {
                    EmptyState(
                        icon = AppIcons.Queue,
                        title = str("queue_empty"),
                        hint = str("playback_hint")
                    )
                }
            } else {
                items(state.queue.size, key = { "q_$it" }) { index ->
                    val ref = state.queue[index]
                    QueueRow(
                        ref = ref,
                        index = index,
                        count = state.queue.size,
                        current = index == state.currentIndex,
                        onPlay = {
                            vm.playIndex(index)
                            actions.requestTab(Tabs.PLAYER)
                        },
                        onUp = { if (index > 0) vm.moveQueueItem(index, index - 1) },
                        onDown = {
                            if (index < state.queue.size - 1) vm.moveQueueItem(index, index + 1)
                        },
                        onRemove = { vm.removeQueueItem(index) }
                    )
                }
                item {
                    TextButton(
                        onClick = { showClearQueue = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(str("clear_queue"))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(
                        text = str("saved_playlists"),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showCreatePlaylist = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(str("new_playlist"))
                    }
                }
            }

            if (settings.namedPlaylists.isEmpty()) {
                item {
                    EmptyState(
                        icon = AppIcons.AddPlaylist,
                        title = str("no_playlists"),
                        hint = str("playlists")
                    )
                }
            } else {
                items(
                    settings.namedPlaylists.entries.toList(),
                    key = { "pl_${it.key}" }
                ) { entry ->
                    PlaylistCard(
                        name = entry.key,
                        count = entry.value.size,
                        onOpen = { openedPlaylist = entry.key },
                        onPlay = {
                            vm.playPlaylist(entry.key)
                            actions.requestTab(Tabs.PLAYER)
                        },
                        onAddFiles = { actions.pickMediaForPlaylist(entry.key) },
                        onAddToQueue = { vm.addPlaylistToQueue(entry.key) },
                        onRename = { renameTarget = entry.key },
                        onDelete = { deleteTarget = entry.key }
                    )
                }
            }
        }
    }

    if (showSaveQueue) {
        InputDialog(
            title = str("save_queue"),
            initialValue = state.current?.displayTitle?.substringBeforeLast('.') ?: "",
            label = str("playlist_name"),
            onConfirm = {
                vm.saveQueueAsPlaylist(it)
                showSaveQueue = false
            },
            onDismiss = { showSaveQueue = false }
        )
    }

    if (showCreatePlaylist) {
        InputDialog(
            title = str("new_playlist"),
            label = str("playlist_name"),
            onConfirm = {
                vm.createPlaylist(it)
                showCreatePlaylist = false
            },
            onDismiss = { showCreatePlaylist = false }
        )
    }

    renameTarget?.let { oldName ->
        InputDialog(
            title = str("rename_playlist"),
            initialValue = oldName,
            label = str("playlist_name"),
            onConfirm = {
                vm.renamePlaylist(oldName, it)
                if (openedPlaylist == oldName) openedPlaylist = it.trim()
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { name ->
        ConfirmDialog(
            title = str("delete_playlist"),
            message = str("delete_playlist_confirm", name),
            onConfirm = {
                vm.deletePlaylist(name)
                if (openedPlaylist == name) openedPlaylist = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (showClearQueue) {
        ConfirmDialog(
            title = str("clear_queue"),
            message = str("clear_queue_confirm"),
            onConfirm = { vm.clearQueue() },
            onDismiss = { showClearQueue = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueueRow(
    ref: MediaRef,
    index: Int,
    count: Int,
    current: Boolean,
    onPlay: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit
) {
    val lang = LocalStrings.current.language
    val spokenDur = if (ref.durationMs > 0L) TimeFormat.spokenDuration(ref.durationMs, lang) else ""
    val playAction = hapticClick(onPlay)
    val rowLabel = listOfNotNull(
        str("track_position", index + 1, count),
        ref.displayTitle,
        if (current) str("now_playing") else null,
        spokenDur.takeIf(String::isNotBlank)
    ).joinToString(". ")

    SurfaceCard(selected = current) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .accessibleClick(label = rowLabel, action = playAction, selected = current),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${index + 1}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(24.dp)
            )
            Icon(
                if (ref.isNetwork) AppIcons.Link else AppIcons.File,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (current) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    ref.displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (current) Tag(str("now_playing"))
                    if (ref.durationMs > 0) {
                        Tag(TimeFormat.formatTime(ref.durationMs))
                    }
                    if (ref.isYouTube) Tag("YouTube")
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallIconButton(
                icon = Icons.Default.KeyboardArrowUp,
                description = "${str("move_up")}: ${ref.displayTitle}",
                onClick = onUp,
                enabled = index > 0
            )
            SmallIconButton(
                icon = Icons.Default.KeyboardArrowDown,
                description = "${str("move_down")}: ${ref.displayTitle}",
                onClick = onDown,
                enabled = index < count - 1
            )
            SmallIconButton(
                icon = AppIcons.Trash,
                description = "${str("remove_from_queue")}: ${ref.displayTitle}",
                onClick = onRemove
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartPlaylistCard(
    kind: String,
    count: Int,
    onPlay: () -> Unit,
    onAddToQueue: () -> Unit
) {
    val label = when (kind) {
        SmartPlaylists.FAVORITES -> str("favorites")
        SmartPlaylists.MOST_PLAYED -> str("smart_most_played")
        SmartPlaylists.RECENTLY_ADDED -> str("smart_recently_added")
        else -> str("smart_unfinished")
    }
    val icon = when (kind) {
        SmartPlaylists.FAVORITES -> AppIcons.Heart
        SmartPlaylists.MOST_PLAYED -> AppIcons.Smart
        SmartPlaylists.RECENTLY_ADDED -> AppIcons.Clock
        else -> AppIcons.History
    }
    val playDesc = "${str("play")}: $label"
    val addDesc = "${str("add_to_queue")}: $label"
    SurfaceCard {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    itemsCountLabel(count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        val stackSmart = LocalDensity.current.fontScale >= 1.6f
        if (stackSmart) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onPlay,
                    enabled = count > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = playDesc }
                ) {
                    Text(str("play"), modifier = Modifier.clearAndSetSemantics {})
                }
                OutlinedButton(
                    onClick = onAddToQueue,
                    enabled = count > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = addDesc }
                ) {
                    Text(str("add_to_queue"), modifier = Modifier.clearAndSetSemantics {})
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onPlay,
                    enabled = count > 0,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = playDesc }
                ) {
                    Text(
                        str("play"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
                OutlinedButton(
                    onClick = onAddToQueue,
                    enabled = count > 0,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = addDesc }
                ) {
                    Text(
                        str("add_to_queue"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistCard(
    name: String,
    count: Int,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onAddFiles: () -> Unit,
    onAddToQueue: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val openDesc = "${str("open_playlist")}: $name"
    val playDesc = "${str("play")}: $name"
    val addFilesDesc = "${str("add_files")}: $name"
    val addQueueDesc = "${str("add_to_queue")}: $name"
    val renameDesc = "${str("rename")}: $name"
    val deleteDesc = "${str("delete")}: $name"

    SurfaceCard {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                AppIcons.Queue,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    itemsCountLabel(count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onOpen,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = openDesc }
            ) {
                Text(str("open_playlist"), modifier = Modifier.clearAndSetSemantics {})
            }
            TextButton(
                onClick = onPlay,
                enabled = count > 0,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = playDesc }
            ) {
                Text(str("play"), modifier = Modifier.clearAndSetSemantics {})
            }
            TextButton(
                onClick = onAddFiles,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = addFilesDesc }
            ) {
                Text(str("add_files"), modifier = Modifier.clearAndSetSemantics {})
            }
            TextButton(
                onClick = onAddToQueue,
                enabled = count > 0,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = addQueueDesc }
            ) {
                Text(str("add_to_queue"), modifier = Modifier.clearAndSetSemantics {})
            }
            TextButton(
                onClick = onRename,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = renameDesc }
            ) {
                Text(str("rename"), modifier = Modifier.clearAndSetSemantics {})
            }
            TextButton(
                onClick = onDelete,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = deleteDesc }
            ) {
                Text(str("delete"), modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}
