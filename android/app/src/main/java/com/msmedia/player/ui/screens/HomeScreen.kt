package com.msmedia.player.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.msmedia.player.data.MediaRef
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.ActionTile
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.AppModalBottomSheet
import com.msmedia.player.ui.components.GradientHero
import com.msmedia.player.ui.components.LanguageSwitcherDialog
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SettingRow
import com.msmedia.player.ui.components.SheetHeaderWithClose
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.ui.theme.MSMediaBrand
import com.msmedia.player.util.LocalMediaThumbnail
import com.msmedia.player.util.TimeFormat

private data class HomeTileDef(
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null,
    val badgeText: String? = null,
    val badgeAccessibilityLabel: String? = null,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(vm: PlayerViewModel, state: PlayerUiState, innerPadding: PaddingValues) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    val library by vm.mediaLibrary.collectAsStateWithLifecycle()
    var showBrowseMediaSheet by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.ensureMediaLibraryLoaded()
    }

    val fontScale = LocalDensity.current.fontScale
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        screenWidthDp >= 720 && fontScale < 1.5f -> 2
        screenWidthDp < 340 || fontScale >= 1.85f -> 1
        else -> 2
    }

    val lang = LocalStrings.current.language
    val incompleteCount = settings.incompleteItems.size
    val incompleteBadgeA11y = incompleteCount.takeIf { it > 0 }?.let { itemsCountLabel(it) }
    val librarySummary = if (library.loadedOnce && library.allItems.isNotEmpty()) {
        str("library_subtitle", library.videoItems.size, library.audioItems.size)
    } else {
        str("home_library_desc")
    }

    val primaryTiles = listOf(
        HomeTileDef(
            icon = AppIcons.BrowseMedia,
            title = str("browse_media"),
            subtitle = str("browse_media_desc"),
            accent = MaterialTheme.colorScheme.primary,
            onClick = { showBrowseMediaSheet = true }
        ),
        HomeTileDef(
            icon = AppIcons.Library,
            title = str("nav_library"),
            subtitle = librarySummary,
            accent = MaterialTheme.colorScheme.secondary,
            onClick = { actions.requestTab(Tabs.LIBRARY) }
        ),
        HomeTileDef(
            icon = AppIcons.Incomplete,
            title = str("incomplete_content"),
            subtitle = str("incomplete_content_desc"),
            badgeText = incompleteCount.takeIf { it > 0 }?.toString(),
            badgeAccessibilityLabel = incompleteBadgeA11y,
            accent = MaterialTheme.colorScheme.tertiary,
            onClick = { actions.requestTab(Tabs.INCOMPLETE) }
        ),
        HomeTileDef(
            icon = AppIcons.History,
            title = str("history_title"),
            subtitle = str("history_records"),
            accent = MaterialTheme.colorScheme.primary,
            onClick = { actions.requestTab(Tabs.HISTORY) }
        )
    )

    val recentPreview: List<MediaRef> = remember(settings.recentFiles) {
        settings.recentFiles.take(6)
    }

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("app_name"),
                subtitle = str("app_tagline"),
                icon = AppIcons.BrandMark,
                actions = {
                    SmallIconButton(
                        icon = AppIcons.Language,
                        description = str("language_switcher_title"),
                        onClick = { showLanguageDialog = true }
                    )
                    SmallIconButton(
                        icon = AppIcons.Search,
                        description = str("search_title"),
                        onClick = { actions.requestTab(Tabs.SEARCH) }
                    )
                }
            )
        }

        // Active playback banner ONLY when media is actively loaded (no "Continue where you left off" card)
        if (state.current != null) {
            item {
                val active = state.current
                val progress = if (state.durationMs > 0L) {
                    (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                GradientHero {
                    Text(
                        text = if (state.isPlaying) str("state_playing") else str("state_paused"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF7DD3FC)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = active.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.durationMs > 0L) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF38BDF8),
                            trackColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .clearAndSetSemantics {}
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { actions.requestTab(Tabs.PLAYER) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF38BDF8),
                                contentColor = Color(0xFF002438)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str("nav_player"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item { SectionTitle(str("home_quick_actions")) }

        primaryTiles.chunked(columns).forEach { rowTiles ->
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTiles.forEach { tile ->
                        ActionTile(
                            icon = tile.icon,
                            title = tile.title,
                            subtitle = tile.subtitle,
                            badgeText = tile.badgeText,
                            badgeAccessibilityLabel = tile.badgeAccessibilityLabel,
                            onClick = tile.onClick,
                            accent = tile.accent,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    repeat(columns - rowTiles.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        if (recentPreview.isNotEmpty()) {
            item { SectionTitle(str("search_source_recent")) }
            items(recentPreview, key = { "home_recent:${it.uri}" }) { ref ->
                val isVideo = ref.mimeType.startsWith("video", ignoreCase = true)
                val typeLabel = if (isVideo) str("history_type_video") else str("history_type_audio")
                val spokenDuration = if (ref.durationMs > 0L) TimeFormat.spokenDuration(ref.durationMs, lang) else ""
                val recentA11yLabel = listOf(ref.displayTitle, typeLabel, spokenDuration)
                    .filter(String::isNotBlank)
                    .joinToString(". ")
                SurfaceCard(
                    onClick = {
                        vm.playMediaRef(ref)
                        actions.requestTab(Tabs.PLAYER)
                    },
                    accessibilityLabel = recentA11yLabel
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            LocalMediaThumbnail(
                                uri = ref.uri,
                                isVideo = isVideo,
                                fallbackIcon = if (isVideo) AppIcons.Video else AppIcons.MusicNote,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                ref.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ref.durationMs > 0L) {
                                Text(
                                    TimeFormat.formatTime(ref.durationMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            AppIcons.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showBrowseMediaSheet) {
        BrowseMediaSheet(
            onOpenFile = {
                showBrowseMediaSheet = false
                actions.pickMedia()
            },
            onOpenFolder = {
                showBrowseMediaSheet = false
                actions.pickFolder()
            },
            onOpenUrl = {
                showBrowseMediaSheet = false
                showUrlDialog = true
            },
            onOpenYouTube = {
                showBrowseMediaSheet = false
                actions.openYouTubeSearch()
            },
            onDismiss = { showBrowseMediaSheet = false }
        )
    }

    if (showUrlDialog) {
        OpenStreamUrlDialog(
            onDismiss = { showUrlDialog = false },
            onOpen = { url, title, addToQueue ->
                vm.openUrl(url, title, play = true, addToQueue = addToQueue)
                actions.requestTab(Tabs.PLAYER)
                showUrlDialog = false
            }
        )
    }

    if (showLanguageDialog) {
        LanguageSwitcherDialog(
            selectedLanguage = settings.language,
            onSelect = { vm.setLanguage(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun BrowseMediaSheet(
    onOpenFile: () -> Unit,
    onOpenFolder: () -> Unit,
    onOpenUrl: () -> Unit,
    onOpenYouTube: () -> Unit,
    onDismiss: () -> Unit
) {
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetHeaderWithClose(
                title = str("browse_media"),
                subtitle = str("browse_media_sheet_subtitle"),
                onDismiss = onDismiss
            )
            Spacer(Modifier.height(4.dp))

            BrowseMediaSourceCard(
                icon = AppIcons.File,
                title = str("open_file"),
                subtitle = str("browse_source_file_desc"),
                accent = MaterialTheme.colorScheme.primary,
                onClick = onOpenFile
            )
            BrowseMediaSourceCard(
                icon = AppIcons.Folder,
                title = str("open_folder"),
                subtitle = str("browse_source_folder_desc"),
                accent = MaterialTheme.colorScheme.secondary,
                onClick = onOpenFolder
            )
            BrowseMediaSourceCard(
                icon = AppIcons.Link,
                title = str("open_url"),
                subtitle = str("browse_source_url_desc"),
                accent = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenUrl
            )
            BrowseMediaSourceCard(
                icon = AppIcons.YouTube,
                title = str("youtube_search_tab"),
                subtitle = str("browse_source_youtube_desc"),
                accent = MSMediaBrand.YouTubeAccent,
                onClick = onOpenYouTube
            )
        }
    }
}

@Composable
private fun BrowseMediaSourceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    SurfaceCard(
        onClick = onClick,
        accessibilityLabel = "$title. $subtitle"
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OpenStreamUrlDialog(
    onDismiss: () -> Unit,
    onOpen: (String, String, Boolean) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var addToQueue by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("open_url_title"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(str("url_label")) },
                    placeholder = { Text(str("stream_url_hint")) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(str("name_label")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = addToQueue,
                            role = Role.Checkbox,
                            onValueChange = { addToQueue = it }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = addToQueue, onCheckedChange = null)
                    Spacer(Modifier.width(10.dp))
                    Text(str("add_to_queue"), style = MaterialTheme.typography.bodyLarge)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = url.trim()
                    if (trimmed.isNotEmpty()) {
                        onOpen(trimmed, title.trim(), addToQueue)
                    }
                },
                enabled = url.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(str("open")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
        }
    )
}
