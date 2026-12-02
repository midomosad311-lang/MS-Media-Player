package com.msmedia.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.data.HistoryEntry
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.ConfirmDialog
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.GradientHero
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.accessibleActionSemantics
import com.msmedia.player.ui.components.percentLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat

@Composable
fun HistoryScreen(vm: PlayerViewModel, innerPadding: PaddingValues) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    var showClear by remember { mutableStateOf(false) }

    val history = settings.history.sortedByDescending { it.lastPlayedAt }
    val totalListened = history.sumOf { it.listenedMs.coerceAtLeast(0L) }

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("history_title"),
                subtitle = str("history_count", history.size),
                icon = AppIcons.History,
                onBack = { actions.navigateBack() },
                actions = {
                    if (history.isNotEmpty()) {
                        SmallIconButton(
                            icon = AppIcons.Download,
                            description = str("history_export_csv"),
                            onClick = { actions.exportHistoryCsv() }
                        )
                        SmallIconButton(
                            icon = AppIcons.Trash,
                            description = str("history_clear"),
                            onClick = { showClear = true }
                        )
                    }
                }
            )
        }

        item {
            GradientHero(
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.tertiary
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            str("history_total_listened"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            TimeFormat.formatTime(totalListened, forceHours = totalListened > 0),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.96f),
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.History,
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroStat(
                        value = history.size.toString(),
                        label = str("history_media_count"),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    HeroStat(
                        value = history.sumOf { it.playCount }.toString(),
                        label = str("history_total_plays"),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                EmptyState(
                    icon = AppIcons.History,
                    title = str("history_empty"),
                    hint = str("history_empty_hint")
                )
            }
        } else {
            item { SectionTitle(str("history_records")) }
            items(history, key = { it.uri }) { entry ->
                HistoryCard(
                    entry = entry,
                    favorite = vm.isFavorite(entry.uri),
                    onPlay = {
                        vm.playMediaRef(entry.toMediaRef())
                        actions.requestTab(Tabs.PLAYER)
                    },
                    onRemove = { vm.removeHistoryEntry(entry.uri) },
                    onFavorite = { vm.toggleFavorite(entry.toMediaRef()) },
                    onShare = {
                        val position = TimeFormat.formatTime(entry.lastPositionMs)
                        actions.shareText("${entry.title}\n${entry.uri}\n${position}")
                    }
                )
            }
        }
    }

    if (showClear) {
        ConfirmDialog(
            title = str("history_clear"),
            message = str("history_clear_confirm"),
            onConfirm = { vm.clearHistory() },
            onDismiss = { showClear = false }
        )
    }
}

@Composable
private fun HeroStat(value: String, label: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryCard(
    entry: HistoryEntry,
    favorite: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit
) {
    val ref = entry.toMediaRef()
    val video = entry.isVideo
    val percent = (entry.progressFraction * 100f).toInt().coerceIn(0, 100)
    val hasDuration = entry.durationMs > 0L
    val listenedLabel = if (hasDuration && entry.listenedMs <= entry.durationMs) {
        str(
            "history_listened_of",
            TimeFormat.formatTime(entry.listenedMs),
            TimeFormat.formatTime(entry.durationMs)
        )
    } else {
        str("history_listened_amount", TimeFormat.formatTime(entry.listenedMs))
    }

    SurfaceCard(onClick = onPlay) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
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
                    if (video) AppIcons.Video else AppIcons.Headphones,
                    contentDescription = null,
                    modifier = Modifier.size(27.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title.ifBlank { ref.displayTitle },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Tag(if (video) str("video") else str("search_type_audio"))
                    if (entry.isYouTube) Tag("YouTube")
                    if (entry.isNetwork) Tag(str("open_stream"))
                    Tag(str("history_play_count", entry.playCount))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (hasDuration) {
            LinearProgressIndicator(
                progress = { entry.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.height(5.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                listenedLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (hasDuration) {
                Text(
                    percentLabel(percent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            if (entry.lastPlayedAt > 0L) {
                str("history_last_watched", TimeFormat.formatDateTime(entry.lastPlayedAt))
            } else {
                str("history_not_played")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (entry.lastPositionMs > 0L) {
            Text(
                str("history_last_position", TimeFormat.formatTime(entry.lastPositionMs)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPlay,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    AppIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(str("history_play"))
            }
            SmallIconButton(
                icon = if (favorite) AppIcons.HeartFilled else AppIcons.Heart,
                description = if (favorite) str("remove_favorite") else str("add_favorite"),
                onClick = onFavorite
            )
            SmallIconButton(
                icon = AppIcons.Share,
                description = str("share"),
                onClick = onShare
            )
            TextButton(
                onClick = onRemove,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    AppIcons.Trash,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(str("history_remove"))
            }
        }
    }
}
