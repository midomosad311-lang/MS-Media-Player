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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.ActionTile
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.SwitchRow
import com.msmedia.player.ui.components.accessibleActionSemantics
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.str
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
    var showUrlDialog by remember { mutableStateOf(false) }
    var showYouTubeDialog by remember { mutableStateOf(false) }

    val session = settings.lastSession
    val sessionCurrent = session.items.getOrNull(session.index)
    val fontScale = LocalDensity.current.fontScale
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        screenWidthDp >= 720 && fontScale < 1.5f -> 3
        screenWidthDp < 340 || fontScale >= 1.85f -> 1
        else -> 2
    }

    val homeTiles = listOf(
        HomeTileDef(
            icon = AppIcons.File,
            title = str("open_file"),
            accent = MaterialTheme.colorScheme.primary,
            onClick = { actions.pickMedia() }
        ),
        HomeTileDef(
            icon = AppIcons.Folder,
            title = str("open_folder"),
            accent = MaterialTheme.colorScheme.secondary,
            onClick = { actions.pickFolder() }
        ),
        HomeTileDef(
            icon = AppIcons.Link,
            title = str("open_url"),
            accent = MaterialTheme.colorScheme.tertiary,
            onClick = { showUrlDialog = true }
        ),
        HomeTileDef(
            icon = AppIcons.YouTube,
            title = str("play_youtube"),
            accent = MaterialTheme.colorScheme.error,
            onClick = { showYouTubeDialog = true }
        ),
        HomeTileDef(
            icon = AppIcons.Search,
            title = str("search_title"),
            accent = MaterialTheme.colorScheme.primary,
            onClick = { actions.requestTab(Tabs.SEARCH) }
        ),
        HomeTileDef(
            icon = AppIcons.History,
            title = str("history_title"),
            accent = MaterialTheme.colorScheme.secondary,
            onClick = { actions.requestTab(Tabs.HISTORY) }
        )
    )

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("app_name"),
                icon = AppIcons.PlayArrow
            )
        }

        // Core 6 actions in a responsive equal-height grid — icon + title only, no secondary descriptions.
        homeTiles.chunked(columns).forEach { rowTiles ->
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
                                .heightIn(min = 108.dp)
                        )
                    }
                    repeat(columns - rowTiles.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Only show Resume Last Session when no media is actively loaded (MiniPlayer handles active playback).
        if (state.current == null && sessionCurrent != null) {
            item {
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                AppIcons.Clock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                str("resume_last"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                sessionCurrent.displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                str(
                                    "resume_last_desc",
                                    TimeFormat.formatTime(session.positionMs)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val continueAction = hapticClick {
                        vm.continueLastSession()
                        actions.requestTab(Tabs.PLAYER)
                    }
                    Button(
                        onClick = continueAction,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .accessibleActionSemantics(
                                label = str("continue_playing"),
                                action = continueAction
                            )
                    ) {
                        Icon(
                            AppIcons.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(str("continue_playing"))
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        OpenUrlDialog(
            isYouTube = false,
            onDismiss = { showUrlDialog = false },
            onOpen = { url, title, addToQueue, _ ->
                vm.openUrl(url, title, play = true, addToQueue = addToQueue)
                actions.requestTab(Tabs.PLAYER)
                showUrlDialog = false
            }
        )
    }

    if (showYouTubeDialog) {
        OpenUrlDialog(
            isYouTube = true,
            onDismiss = { showYouTubeDialog = false },
            onOpen = { url, _, _, audioOnly ->
                vm.playYouTube(url, audioOnly = audioOnly)
                actions.requestTab(Tabs.PLAYER)
                showYouTubeDialog = false
            }
        )
    }
}

@Composable
private fun OpenUrlDialog(
    isYouTube: Boolean,
    onDismiss: () -> Unit,
    onOpen: (String, String, Boolean, Boolean) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var addToQueue by remember { mutableStateOf(false) }
    var audioOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isYouTube) str("youtube_url") else str("open_url_title"))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val urlLabel = str("url_label")
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(urlLabel) },
                    placeholder = {
                        Text(
                            if (isYouTube) str("youtube_url_hint")
                            else str("stream_url_hint")
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (!isYouTube) {
                    val nameLabel = str("name_label")
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(nameLabel) },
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
                        Checkbox(
                            checked = addToQueue,
                            onCheckedChange = null
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(str("add_to_queue"), style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    SwitchRow(
                        title = str("youtube_audio_only"),
                        checked = audioOnly,
                        onCheckedChange = { audioOnly = it }
                    )
                }
                if (isYouTube) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        str("youtube_disclaimer"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = url.trim()
                    if (trimmed.isNotEmpty()) {
                        onOpen(trimmed, title.trim(), addToQueue, audioOnly)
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
