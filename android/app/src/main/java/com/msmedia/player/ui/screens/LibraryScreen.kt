package com.msmedia.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.msmedia.player.data.DeviceMediaItem
import com.msmedia.player.data.LibrarySortOrder
import com.msmedia.player.data.MediaLibraryFilter
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SelectableChip
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.accessibleClick
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.LocalMediaThumbnail
import com.msmedia.player.util.TimeFormat

private const val LIB_TAB_VIDEO = "video"
private const val LIB_TAB_AUDIO = "audio"
private const val LIB_TAB_FOLDERS = "folders"

@Composable
fun LibraryScreen(
    vm: PlayerViewModel,
    innerPadding: PaddingValues
) {
    val actions = LocalAppActions.current
    val library by vm.mediaLibrary.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    var activeTab by rememberSaveable { mutableStateOf(LIB_TAB_VIDEO) }
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var sortOrderName by rememberSaveable { mutableStateOf(LibrarySortOrder.DATE_ADDED.name) }
    val sortOrder = remember(sortOrderName) {
        runCatching { LibrarySortOrder.valueOf(sortOrderName) }.getOrDefault(LibrarySortOrder.DATE_ADDED)
    }

    LaunchedEffect(Unit) {
        vm.ensureMediaLibraryLoaded()
    }

    BackHandler(enabled = selectedFolder != null) {
        selectedFolder = null
    }

    val baseItems = remember(library, activeTab, selectedFolder) {
        when {
            selectedFolder != null -> library.allItems
            activeTab == LIB_TAB_VIDEO -> library.videoItems
            activeTab == LIB_TAB_AUDIO -> library.audioItems
            else -> library.allItems
        }
    }

    val filteredItems = remember(baseItems, filterQuery, sortOrder, selectedFolder) {
        MediaLibraryFilter.filterAndSort(
            items = baseItems,
            query = filterQuery,
            sortOrder = sortOrder,
            folderFilter = selectedFolder
        )
    }

    val folders = remember(library.allItems) {
        MediaLibraryFilter.groupByFolder(library.allItems)
    }

    val needsPermissionForTab = when (activeTab) {
        LIB_TAB_VIDEO -> !library.hasVideoPermission
        LIB_TAB_AUDIO -> !library.hasAudioPermission
        else -> !library.hasAnyPermission
    }

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = selectedFolder ?: str("nav_library"),
                subtitle = if (selectedFolder != null) {
                    itemsCountLabel(filteredItems.size)
                } else {
                    str("library_subtitle", library.videoItems.size, library.audioItems.size)
                },
                icon = if (selectedFolder != null) AppIcons.Folder else AppIcons.Library,
                onBack = if (selectedFolder != null) {
                    { selectedFolder = null }
                } else null,
                actions = {
                    SmallIconButton(
                        icon = AppIcons.Refresh,
                        description = str("library_refresh"),
                        onClick = { vm.refreshMediaLibrary() }
                    )
                    SmallIconButton(
                        icon = AppIcons.Folder,
                        description = str("open_folder"),
                        onClick = { actions.pickFolder() }
                    )
                }
            )
        }

        if (selectedFolder == null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectableChip(
                        label = "${str("search_type_video")} (${library.videoItems.size})",
                        selected = activeTab == LIB_TAB_VIDEO,
                        role = Role.Tab,
                        onClick = { activeTab = LIB_TAB_VIDEO }
                    )
                    SelectableChip(
                        label = "${str("search_type_audio")} (${library.audioItems.size})",
                        selected = activeTab == LIB_TAB_AUDIO,
                        role = Role.Tab,
                        onClick = { activeTab = LIB_TAB_AUDIO }
                    )
                    SelectableChip(
                        label = "${str("library_folders")} (${folders.size})",
                        selected = activeTab == LIB_TAB_FOLDERS,
                        role = Role.Tab,
                        onClick = { activeTab = LIB_TAB_FOLDERS }
                    )
                }
            }
        }

        if (library.loading && !library.loadedOnce) {
            item {
                SurfaceCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                liveRegion = LiveRegionMode.Polite
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(str("library_scanning"), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        } else if (needsPermissionForTab && filteredItems.isEmpty()) {
            item {
                SurfaceCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            str("library_permission_title"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            str("library_permission_desc"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { actions.requestMediaPermission() },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(str("library_grant_permission"))
                            }
                            OutlinedButton(
                                onClick = { actions.pickMedia() },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(str("open_file"))
                            }
                        }
                    }
                }
            }
        } else if (activeTab == LIB_TAB_FOLDERS && selectedFolder == null) {
            if (folders.isEmpty()) {
                item {
                    EmptyState(
                        icon = AppIcons.Folder,
                        title = str("library_empty_title"),
                        hint = str("library_empty_hint"),
                        action = {
                            Button(
                                onClick = { actions.pickFolder() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("open_folder"))
                            }
                        }
                    )
                }
            } else {
                itemsIndexed(folders, key = { _, pair -> "folder:${pair.first}" }) { _, (folderName, list) ->
                    val folderCountLabel = itemsCountLabel(list.size)
                    val openFolderAction = hapticClick { selectedFolder = folderName }
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .accessibleClick(
                                        label = "$folderName. $folderCountLabel",
                                        action = openFolderAction
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        AppIcons.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        folderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        folderCountLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            SmallIconButton(
                                icon = AppIcons.PlayArrow,
                                description = "${str("play")}: $folderName",
                                onClick = {
                                    vm.openMediaRefs(list.map { it.toMediaRef() }, startIndex = 0, play = true)
                                    actions.requestTab(Tabs.PLAYER)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // Inline filter + sort + Play All / Shuffle
            item {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(str("library_filter_hint")) },
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                    trailingIcon = if (filterQuery.isNotEmpty()) {
                        {
                            SmallIconButton(
                                icon = AppIcons.Close,
                                description = str("search_clear"),
                                onClick = { filterQuery = "" }
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectableChip(
                        label = str("search_sort_recent"),
                        selected = sortOrder == LibrarySortOrder.DATE_ADDED,
                        role = Role.RadioButton,
                        onClick = { sortOrderName = LibrarySortOrder.DATE_ADDED.name }
                    )
                    SelectableChip(
                        label = str("search_sort_name"),
                        selected = sortOrder == LibrarySortOrder.TITLE,
                        role = Role.RadioButton,
                        onClick = { sortOrderName = LibrarySortOrder.TITLE.name }
                    )
                    SelectableChip(
                        label = str("library_sort_duration"),
                        selected = sortOrder == LibrarySortOrder.DURATION,
                        role = Role.RadioButton,
                        onClick = { sortOrderName = LibrarySortOrder.DURATION.name }
                    )
                    if (activeTab == LIB_TAB_AUDIO || selectedFolder != null) {
                        SelectableChip(
                            label = str("library_sort_artist"),
                            selected = sortOrder == LibrarySortOrder.ARTIST,
                            role = Role.RadioButton,
                            onClick = { sortOrderName = LibrarySortOrder.ARTIST.name }
                        )
                    }
                }
            }

            if (filteredItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                vm.openMediaRefs(filteredItems.map { it.toMediaRef() }, startIndex = 0, play = true)
                                actions.requestTab(Tabs.PLAYER)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str("library_play_all"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                val shuffled = filteredItems.shuffled()
                                vm.openMediaRefs(shuffled.map { it.toMediaRef() }, startIndex = 0, play = true)
                                actions.requestTab(Tabs.PLAYER)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str("shuffle"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    EmptyState(
                        icon = if (activeTab == LIB_TAB_VIDEO) AppIcons.Video else AppIcons.MusicNote,
                        title = if (filterQuery.isNotBlank()) str("no_results") else str("library_empty_title"),
                        hint = if (filterQuery.isNotBlank()) str("search_empty_hint") else str("library_empty_hint"),
                        action = {
                            Button(
                                onClick = { actions.pickMedia() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("open_file"))
                            }
                        }
                    )
                }
            } else {
                itemsIndexed(filteredItems, key = { _, item -> "lib:${item.uri}" }) { index, item ->
                    LibraryMediaCard(
                        item = item,
                        favorite = vm.isFavorite(item.uri),
                        onPlay = {
                            vm.openMediaRefs(
                                refs = filteredItems.map { it.toMediaRef() },
                                startIndex = index,
                                play = true
                            )
                            actions.requestTab(Tabs.PLAYER)
                        },
                        onAddToQueue = { vm.addRefsToQueue(listOf(item.toMediaRef())) },
                        onToggleFavorite = { vm.toggleFavorite(item.toMediaRef()) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun LibraryMediaCard(
    item: DeviceMediaItem,
    favorite: Boolean,
    onPlay: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val lang = LocalStrings.current.language
    val metaLine = buildList {
        if (item.artist.isNotBlank()) add(item.artist)
        if (item.album.isNotBlank()) add(item.album)
        if (item.isVideo && item.width > 0 && item.height > 0) add("${item.width}×${item.height}")
        if (item.folder.isNotBlank()) add(item.folder)
    }.distinctBy { it.lowercase() }.joinToString(" · ")
    val durationText = if (item.durationMs > 0L) TimeFormat.formatTime(item.durationMs) else ""
    val spokenDurationText = if (item.durationMs > 0L) TimeFormat.spokenDuration(item.durationMs, lang) else ""
    val mediaTypeLabel = if (item.isVideo) str("history_type_video") else str("history_type_audio")
    val playCardLabel = listOf(item.title, mediaTypeLabel, metaLine, spokenDurationText)
        .filter(String::isNotBlank)
        .joinToString(". ")
    val playAction = hapticClick(onPlay)

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .accessibleClick(
                        label = playCardLabel,
                        action = playAction
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(if (item.isVideo) 84.dp else 52.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    LocalMediaThumbnail(
                        uri = item.uri,
                        isVideo = item.isVideo,
                        fallbackIcon = if (item.isVideo) AppIcons.Video else AppIcons.MusicNote,
                        modifier = Modifier.fillMaxWidth().fillMaxHeight()
                    )
                    if (item.isVideo && durationText.isNotBlank()) {
                        Surface(
                            color = Color(0xCC000000),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = durationText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (metaLine.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!item.isVideo && durationText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Tag(durationText)
                    }
                }
            }
            SmallIconButton(
                icon = if (favorite) AppIcons.HeartFilled else AppIcons.Heart,
                description = "${if (favorite) str("remove_favorite") else str("add_favorite")}: ${item.title}",
                checked = favorite,
                onClick = onToggleFavorite
            )
            SmallIconButton(
                icon = AppIcons.AddPlaylist,
                description = "${str("add_to_queue")}: ${item.title}",
                onClick = onAddToQueue
            )
        }
    }
}
