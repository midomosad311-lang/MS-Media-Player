package com.msmedia.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.data.MediaRef
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SelectableChip
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat
import java.util.Locale

private const val SCOPE_ALL = "all"
private const val SCOPE_FILES = "files"
private const val SCOPE_PLAYLISTS = "playlists"
private const val SCOPE_BOOKMARKS = "bookmarks"
private const val SCOPE_HISTORY = "history"
private const val SCOPE_URLS = "urls"

private const val TYPE_ALL = "all"
private const val TYPE_AUDIO = "audio"
private const val TYPE_VIDEO = "video"

private const val SORT_RECENT = "recent"
private const val SORT_NAME = "name"

private data class SearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val sourceKey: String,
    val icon: ImageVector,
    val isVideo: Boolean?,
    val isNetwork: Boolean,
    val queryText: String,
    val sortTime: Long,
    val action: () -> Unit
)

@Composable
fun SearchScreen(
    vm: PlayerViewModel,
    state: PlayerUiState,
    innerPadding: PaddingValues
) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    val focusManager = LocalFocusManager.current

    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SCOPE_ALL) }
    var type by remember { mutableStateOf(TYPE_ALL) }
    var sort by remember { mutableStateOf(SORT_RECENT) }

    val sourceRecent = str("search_source_recent")
    val sourceHistory = str("search_source_history")
    val sourcePlaylist = str("search_source_playlist")
    val sourceBookmark = str("search_source_bookmark")
    val sourceUrl = str("search_source_url")
    val audioLabel = str("search_type_audio")
    val videoLabel = str("search_type_video")
    val openStreamLabel = str("open_stream")
    val mediaFileLabel = str("media_file")
    val currentQueueLabel = str("current_queue")

    val knownRefs = LinkedHashMap<String, MediaRef>()
    fun rememberRef(ref: MediaRef) {
        if (ref.uri.isNotBlank()) knownRefs.putIfAbsent(ref.uri, ref)
    }
    settings.recentFiles.forEach(::rememberRef)
    settings.lastSession.items.forEach(::rememberRef)
    state.queue.forEach(::rememberRef)
    settings.namedPlaylists.values.forEach { list -> list.forEach(::rememberRef) }
    settings.history.forEach { rememberRef(it.toMediaRef()) }

    val results = mutableListOf<SearchResult>()
    val seen = mutableSetOf<String>()

    @Composable
    fun addFileRef(ref: MediaRef, source: String, timestamp: Long) {
        if (ref.uri.isBlank() || !seen.add("file:${ref.uri}")) return
        val video = isVideoRef(ref)
        val typeKey = if (video) videoLabel else audioLabel
        results += SearchResult(
            id = "file:${ref.uri}",
            title = ref.displayTitle,
            subtitle = listOfNotNull(
                ref.mimeType.substringAfter('/', "").uppercase(Locale.US)
                    .takeIf { it.isNotBlank() },
                TimeFormat.formatTime(ref.durationMs).takeIf { ref.durationMs > 0 },
                if (ref.isNetwork) openStreamLabel else mediaFileLabel
            ).joinToString(" · "),
            sourceKey = source,
            icon = if (video) AppIcons.Video else AppIcons.Headphones,
            isVideo = video,
            isNetwork = ref.isNetwork,
            queryText = listOf(ref.displayTitle, ref.uri, ref.mimeType, source, typeKey)
                .joinToString(" "),
            sortTime = timestamp,
            action = {
                vm.playMediaRef(ref)
                actions.requestTab(Tabs.PLAYER)
            }
        )
    }

    if (scope == SCOPE_ALL || scope == SCOPE_FILES) {
        for (ref in settings.recentFiles) {
            addFileRef(ref, sourceRecent, ref.addedAt)
        }
        for (ref in settings.lastSession.items) {
            addFileRef(ref, sourceRecent, settings.lastSession.positionMs)
        }
        for (ref in state.queue) {
            addFileRef(ref, currentQueueLabel, ref.addedAt)
        }
    }

    if (scope == SCOPE_ALL || scope == SCOPE_HISTORY) {
        for (entry in settings.history) {
            if (!seen.add("file:${entry.uri}")) continue
            val ref = entry.toMediaRef()
            val video = entry.isVideo || isVideoRef(ref)
            val typeKey = if (video) videoLabel else audioLabel
            val listenedLabel = str(
                "history_listened_amount",
                TimeFormat.formatTime(entry.listenedMs)
            )
            results += SearchResult(
                id = "history:${entry.uri}",
                title = entry.title.ifBlank { ref.displayTitle },
                subtitle = buildString {
                    append(listenedLabel)
                    if (entry.durationMs > 0) {
                        append(" · ")
                        append(TimeFormat.formatTime(entry.durationMs))
                    }
                    if (entry.lastPlayedAt > 0) {
                        append(" · ")
                        append(TimeFormat.formatDate(entry.lastPlayedAt))
                    }
                },
                sourceKey = sourceHistory,
                icon = if (video) AppIcons.Video else AppIcons.Headphones,
                isVideo = video,
                isNetwork = entry.isNetwork,
                queryText = listOf(
                    entry.title, entry.uri, entry.mimeType,
                    sourceHistory, typeKey
                ).joinToString(" "),
                sortTime = entry.lastPlayedAt,
                action = {
                    vm.playMediaRef(ref)
                    actions.requestTab(Tabs.PLAYER)
                }
            )
        }
    }

    if (scope == SCOPE_ALL || scope == SCOPE_PLAYLISTS) {
        for ((name, items) in settings.namedPlaylists) {
            results += SearchResult(
                id = "playlist:$name",
                title = name,
                subtitle = itemsCountLabel(items.size),
                sourceKey = sourcePlaylist,
                icon = AppIcons.Queue,
                isVideo = null,
                isNetwork = false,
                queryText = buildString {
                    append(name)
                    append(' ')
                    append(sourcePlaylist)
                    items.forEach { append(' ').append(it.displayTitle) }
                },
                sortTime = items.maxOfOrNull { it.addedAt } ?: 0L,
                action = {
                    vm.playPlaylist(name)
                    actions.requestTab(Tabs.PLAYER)
                }
            )
        }
    }

    if (scope == SCOPE_ALL || scope == SCOPE_BOOKMARKS) {
        settings.bookmarks.forEach { (uri, bookmarks) ->
            val ref = knownRefs[uri] ?: MediaRef(
                uri = uri,
                title = uri.substringAfterLast('/').ifBlank { uri }
            )
            bookmarks.forEach { bookmark ->
                val video = isVideoRef(ref)
                val typeKey = if (video) videoLabel else audioLabel
                results += SearchResult(
                    id = "bookmark:${bookmark.id}:$uri",
                    title = bookmark.name,
                    subtitle = "${ref.displayTitle} · " +
                        TimeFormat.formatTime(bookmark.positionMs),
                    sourceKey = sourceBookmark,
                    icon = AppIcons.Bookmark,
                    isVideo = video,
                    isNetwork = ref.isNetwork,
                    queryText = listOf(
                        bookmark.name, ref.displayTitle, uri, sourceBookmark, typeKey
                    ).joinToString(" "),
                    sortTime = bookmark.createdAt,
                    action = {
                        vm.openMediaRefs(
                            listOf(ref),
                            positionMs = bookmark.positionMs
                        )
                        actions.requestTab(Tabs.PLAYER)
                    }
                )
            }
        }
    }

    if (scope == SCOPE_ALL || scope == SCOPE_URLS) {
        settings.recentUrls.forEach { url ->
            val known = knownRefs[url]
            val video = known?.let(::isVideoRef) ?: false
            results += SearchResult(
                id = "url:$url",
                title = known?.displayTitle ?: url,
                subtitle = url,
                sourceKey = sourceUrl,
                icon = AppIcons.Link,
                isVideo = known?.let(::isVideoRef),
                isNetwork = true,
                queryText = listOf(url, known?.displayTitle.orEmpty(), sourceUrl)
                    .joinToString(" "),
                sortTime = known?.addedAt ?: 0L,
                action = {
                    vm.openUrl(url, "")
                    actions.requestTab(Tabs.PLAYER)
                }
            )
        }
    }

    val trimmedQuery = query.trim()
    val filtered = results.filter { result ->
        val matchesText = trimmedQuery.isBlank() ||
            result.queryText.contains(trimmedQuery, ignoreCase = true)
        val matchesType = when (type) {
            TYPE_AUDIO -> result.isVideo == false
            TYPE_VIDEO -> result.isVideo == true
            else -> true
        }
        matchesText && matchesType
    }.let { list ->
        if (sort == SORT_NAME) {
            list.sortedBy { it.title.lowercase(Locale.getDefault()) }
        } else {
            list.sortedByDescending { it.sortTime }
        }
    }

    val directUrl = trimmedQuery.takeIf { looksLikeUrl(it) }
    val totalCount = filtered.size + if (directUrl != null) 1 else 0

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("search_title"),
                subtitle = str("search_subtitle"),
                icon = AppIcons.Search,
                onBack = { actions.navigateBack() },
                actions = {
                    if (query.isNotEmpty()) {
                        SmallIconButton(
                            icon = AppIcons.Close,
                            description = str("search_clear"),
                            onClick = { query = "" }
                        )
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(str("search_field_label")) },
                placeholder = { Text(str("search_hint")) },
                leadingIcon = {
                    Icon(AppIcons.Search, contentDescription = null)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                ),
                shape = RoundedCornerShape(18.dp)
            )
        }

        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        AppIcons.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        str("search_filters"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Spacer(Modifier.height(8.dp))
                FilterChips(
                    title = str("search_scope"),
                    options = listOf(
                        SCOPE_ALL to str("search_scope_all"),
                        SCOPE_FILES to str("search_scope_files"),
                        SCOPE_PLAYLISTS to str("search_scope_playlists"),
                        SCOPE_BOOKMARKS to str("search_scope_bookmarks"),
                        SCOPE_HISTORY to str("search_scope_history"),
                        SCOPE_URLS to str("search_scope_urls")
                    ),
                    selected = scope,
                    onSelect = { scope = it }
                )
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    title = str("search_type"),
                    options = listOf(
                        TYPE_ALL to str("search_type_all"),
                        TYPE_AUDIO to str("search_type_audio"),
                        TYPE_VIDEO to str("search_type_video")
                    ),
                    selected = type,
                    onSelect = { type = it }
                )
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    title = str("search_sort"),
                    options = listOf(
                        SORT_RECENT to str("search_sort_recent"),
                        SORT_NAME to str("search_sort_name")
                    ),
                    selected = sort,
                    onSelect = { sort = it }
                )
            }
        }

        if (trimmedQuery.isBlank()) {
            item {
                SurfaceCard {
                    Text(
                        str("search_start_hint"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        str("search_scope_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            if (directUrl != null) {
                item {
                    val stackDirect = LocalDensity.current.fontScale >= 1.5f
                    val openDirectAction: () -> Unit = {
                        val target = if (directUrl.startsWith("www.")) {
                            "https://$directUrl"
                        } else {
                            directUrl
                        }
                        vm.openUrl(target, "")
                        actions.requestTab(Tabs.PLAYER)
                    }
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AppIcons.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    str("search_open_url"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    directUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!stackDirect) {
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = openDirectAction,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(str("open")) }
                            }
                        }
                        if (stackDirect) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = openDirectAction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) { Text(str("open")) }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(
                        str("search_results_count", totalCount),
                        Modifier.weight(1f)
                    )
                    Text(
                        str("search_active_filters"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (filtered.isEmpty()) {
                if (directUrl == null) {
                    item {
                        EmptyState(
                            icon = AppIcons.Search,
                            title = str("no_results"),
                            hint = str("search_empty_hint")
                        )
                    }
                }
            } else {
                items(
                    filtered,
                    key = { it.id }
                ) { result ->
                    SearchResultCard(result)
                }
            }
        }
    }
}

@Composable
private fun FilterChips(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (value, label) ->
                SelectableChip(
                    label = label,
                    selected = selected == value,
                    onClick = { onSelect(value) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResultCard(result: SearchResult) {
    SurfaceCard(
        onClick = result.action,
        accessibilityLabel = "${result.title}. ${result.subtitle}"
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    result.icon,
                    contentDescription = null,
                    modifier = Modifier.size(25.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Text(
                    result.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    result.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Tag(result.sourceKey)
                    if (result.isVideo == true) {
                        Tag(str("video"))
                    } else if (result.isVideo == false) {
                        Tag(str("search_type_audio"))
                    }
                    if (result.isNetwork) Tag(str("open_stream"))
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    AppIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

private fun looksLikeUrl(value: String): Boolean {
    val lower = value.lowercase(Locale.US)
    return lower.startsWith("http://") || lower.startsWith("https://") ||
        lower.startsWith("rtsp://") || lower.startsWith("rtmp://") ||
        lower.startsWith("rtmps://") || lower.startsWith("www.")
}

private fun isVideoRef(ref: MediaRef): Boolean {
    if (ref.mimeType.startsWith("video", ignoreCase = true)) return true
    if (ref.mimeType.startsWith("audio", ignoreCase = true)) return false
    val path = ref.uri.substringBefore('?').lowercase(Locale.US)
    return VIDEO_EXTENSIONS.any { path.endsWith(it) }
}

private val VIDEO_EXTENSIONS = listOf(
    ".mp4", ".mkv", ".webm", ".mov", ".avi", ".m4v", ".ts", ".3gp", ".flv"
)
