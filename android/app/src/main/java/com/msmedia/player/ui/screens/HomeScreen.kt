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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.msmedia.player.data.MediaRef
import com.msmedia.player.data.Themes
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.ActionTile
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.GradientHero
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.accessibleActionSemantics
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.str
import com.msmedia.player.ui.theme.MSMediaBrand
import com.msmedia.player.ui.theme.isResolvedDarkTheme
import com.msmedia.player.util.LocalMediaThumbnail
import com.msmedia.player.util.TimeFormat

private data class HomeTileDef(
    val icon: ImageVector,
    val title: String,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(vm: PlayerViewModel, state: PlayerUiState, innerPadding: PaddingValues) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    val library by vm.mediaLibrary.collectAsStateWithLifecycle()
    var showUrlDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.ensureMediaLibraryLoaded()
    }

    val isDark = isResolvedDarkTheme(settings.theme)
    val session = settings.lastSession
    val sessionCurrent = session.items.getOrNull(session.index)
    val fontScale = LocalDensity.current.fontScale
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        screenWidthDp >= 720 && fontScale < 1.5f -> 3
        screenWidthDp < 340 || fontScale >= 1.85f -> 1
        else -> 2
    }

    val quickActions = listOf(
        HomeTileDef(
            icon = AppIcons.Library,
            title = str("nav_library"),
            accent = MaterialTheme.colorScheme.primary,
            onClick = { actions.requestTab(Tabs.LIBRARY) }
        ),
        HomeTileDef(
            icon = AppIcons.YouTube,
            title = str("youtube_search_tab"),
            accent = MSMediaBrand.YouTubeAccent,
            onClick = { actions.openYouTubeSearch() }
        ),
        HomeTileDef(
            icon = AppIcons.File,
            title = str("open_file"),
            accent = MaterialTheme.colorScheme.secondary,
            onClick = { actions.pickMedia() }
        ),
        HomeTileDef(
            icon = AppIcons.Folder,
            title = str("open_folder"),
            accent = MaterialTheme.colorScheme.tertiary,
            onClick = { actions.pickFolder() }
        ),
        HomeTileDef(
            icon = AppIcons.Link,
            title = str("open_url"),
            accent = MaterialTheme.colorScheme.primary,
            onClick = { showUrlDialog = true }
        ),
        HomeTileDef(
            icon = AppIcons.History,
            title = str("history_title"),
            accent = MaterialTheme.colorScheme.secondary,
            onClick = { actions.requestTab(Tabs.HISTORY) }
        )
    )

    val recentPreview: List<MediaRef> = remember(settings.recentFiles, library.allItems) {
        if (settings.recentFiles.isNotEmpty()) {
            settings.recentFiles.take(6)
        } else {
            library.allItems.take(6).map { it.toMediaRef() }
        }
    }

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("app_name"),
                subtitle = str("app_tagline"),
                icon = AppIcons.BrandMark,
                actions = {
                    SmallIconButton(
                        icon = AppIcons.ThemeToggle,
                        description = if (isDark) str("theme_light") else str("theme_dark"),
                        onClick = {
                            val next = if (isDark) Themes.LIGHT else Themes.DARK
                            vm.updateSettings({ it.copy(theme = next) }, reloadService = false)
                        }
                    )
                    SmallIconButton(
                        icon = AppIcons.Search,
                        description = str("search_title"),
                        onClick = { actions.requestTab(Tabs.SEARCH) }
                    )
                }
            )
        }

        // Hero Banner: Now Playing OR Continue Last Session OR Ready Brand Banner
        item {
            GradientHero {
                when {
                    state.current != null -> {
                        val active = state.current
                        val progress = if (state.durationMs > 0L) {
                            (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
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

                    sessionCurrent != null -> {
                        Text(
                            text = str("resume_last"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF7DD3FC)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sessionCurrent.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = str("resume_last_desc", TimeFormat.formatTime(session.positionMs)),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(12.dp))
                        val continueAction = hapticClick {
                            vm.continueLastSession()
                            actions.requestTab(Tabs.PLAYER)
                        }
                        Button(
                            onClick = continueAction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF38BDF8),
                                contentColor = Color(0xFF002438)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .accessibleActionSemantics(
                                    label = str("continue_playing"),
                                    action = continueAction
                                )
                        ) {
                            Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str("continue_playing"), fontWeight = FontWeight.Bold)
                        }
                    }

                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = str("home_hero_ready_title"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = str(
                                        "library_subtitle",
                                        library.videoItems.size,
                                        library.audioItems.size
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { actions.requestTab(Tabs.LIBRARY) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF38BDF8),
                                    contentColor = Color(0xFF002438)
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(str("nav_library"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle(str("home_quick_actions")) }

        quickActions.chunked(columns).forEach { rowTiles ->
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(
                        text = if (settings.recentFiles.isNotEmpty()) str("search_source_recent") else str("nav_library"),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { actions.requestTab(Tabs.LIBRARY) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(str("nav_library"))
                    }
                }
            }
            items(recentPreview, key = { "home_recent:${it.uri}" }) { ref ->
                val isVideo = ref.mimeType.startsWith("video", ignoreCase = true)
                SurfaceCard(
                    onClick = {
                        vm.playMediaRef(ref)
                        actions.requestTab(Tabs.PLAYER)
                    },
                    accessibilityLabel = ref.displayTitle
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
                                modifier = Modifier.fillMaxWidth().fillMaxHeight()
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
        title = { Text(str("open_url_title")) },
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
                enabled = url.isNotBlank()
            ) { Text(str("open")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str("cancel")) }
        }
    )
}
