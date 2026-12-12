package com.msmedia.player.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.data.HistoryItemTypes
import com.msmedia.player.data.IncompleteMediaItem
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.ConfirmDialog
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.historyItemTypeLabel
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.percentLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat

/**
 * Displays every media item that the user started playing and has not yet
 * completed (audio, video, streams, YouTube). Items are added when playback
 * begins and removed automatically upon actual playback completion, completely
 * independent of the operations History log.
 */
@Composable
fun IncompleteContentScreen(vm: PlayerViewModel, innerPadding: PaddingValues) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val items = remember(settings.incompleteItems) {
        settings.incompleteItems.sortedByDescending { it.updatedAt }
    }

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("incomplete_content"),
                subtitle = itemsCountLabel(items.size),
                icon = AppIcons.Incomplete,
                onBack = { actions.navigateBack() },
                actions = {
                    if (items.isNotEmpty()) {
                        SmallIconButton(
                            icon = AppIcons.Trash,
                            description = str("incomplete_clear"),
                            onClick = { showClearConfirm = true }
                        )
                    }
                }
            )
        }

        if (items.isEmpty()) {
            item {
                EmptyState(
                    icon = AppIcons.Incomplete,
                    title = str("incomplete_empty_title"),
                    hint = str("incomplete_empty_hint")
                )
            }
        } else {
            items(items, key = { "incomplete:${it.uri}" }) { item ->
                IncompleteMediaCard(
                    item = item,
                    onResume = {
                        vm.resumeIncompleteItem(item)
                        actions.requestTab(Tabs.PLAYER)
                    },
                    onRestart = {
                        vm.playIncompleteFromStart(item)
                        actions.requestTab(Tabs.PLAYER)
                    },
                    onRemove = { vm.removeIncompleteItem(item.uri) }
                )
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = str("incomplete_clear"),
            message = str("incomplete_clear_confirm"),
            onConfirm = { vm.clearIncompleteItems() },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IncompleteMediaCard(
    item: IncompleteMediaItem,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onRemove: () -> Unit
) {
    val icon = when (item.itemType) {
        HistoryItemTypes.VIDEO -> AppIcons.Video
        HistoryItemTypes.YOUTUBE -> AppIcons.YouTube
        HistoryItemTypes.URL -> AppIcons.Link
        else -> AppIcons.Headphones
    }
    val lang = LocalStrings.current.language
    val typeText = historyItemTypeLabel(item.itemType)
    val hasDuration = item.durationMs > 0L
    val percent = (item.progressFraction * 100f).toInt().coerceIn(0, 100)
    val dateText = TimeFormat.formatOperationDate(item.updatedAt)
    val timeText = TimeFormat.formatOperationTime12h(
        timestampMs = item.updatedAt,
        amLabel = str("time_am"),
        pmLabel = str("time_pm")
    )
    val spokenLastPos = TimeFormat.spokenDuration(item.lastPositionMs, lang)
    val spokenDuration = if (hasDuration) TimeFormat.spokenDuration(item.durationMs, lang) else ""
    val cardSummary = buildList {
        add(item.displayTitle)
        add(typeText)
        if (item.lastPositionMs > 0L) {
            if (hasDuration) {
                add(str("seek_slider_state", spokenLastPos, spokenDuration, percentLabel(percent)))
            } else {
                add(str("history_last_position", spokenLastPos))
            }
        }
        if (dateText.isNotBlank() || timeText.isNotBlank()) {
            add("${str("history_date_label")}: $dateText, ${str("history_time_label")}: $timeText")
        }
    }.joinToString(". ")
    val resumeDesc = "${str("resume_playback")}: ${item.displayTitle}"
    val restartDesc = "${str("start_from_beginning")}: ${item.displayTitle}"
    val removeDesc = "${str("remove")}: ${item.displayTitle}"

    SurfaceCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = cardSummary }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(15.dp))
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
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(25.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Tag(typeText)
                        if (item.lastPositionMs > 0L) {
                            Tag(
                                if (hasDuration) {
                                    "${TimeFormat.formatTime(item.lastPositionMs)} / ${TimeFormat.formatTime(item.durationMs)}"
                                } else {
                                    TimeFormat.formatTime(item.lastPositionMs)
                                }
                            )
                        }
                    }
                }
            }

            if (hasDuration) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clearAndSetSemantics {}
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = str("history_last_position", TimeFormat.formatTime(item.lastPositionMs)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = percentLabel(percent),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (dateText.isNotBlank() || timeText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${str("history_date_label")}: $dateText  ·  ${str("history_time_label")}: $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onResume,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = resumeDesc }
            ) {
                Icon(
                    AppIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(str("resume_playback"), modifier = Modifier.clearAndSetSemantics {})
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = restartDesc }
            ) {
                Text(str("start_from_beginning"), modifier = Modifier.clearAndSetSemantics {})
            }
            TextButton(
                onClick = onRemove,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = removeDesc }
            ) {
                Icon(
                    AppIcons.Trash,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(str("remove"), modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}
