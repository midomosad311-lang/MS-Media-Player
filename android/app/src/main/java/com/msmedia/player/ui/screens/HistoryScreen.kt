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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.data.HistoryItemTypes
import com.msmedia.player.data.HistoryOperation
import com.msmedia.player.data.HistoryOperationsLogic
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.Tabs
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.AppModalBottomSheet
import com.msmedia.player.ui.components.ConfirmDialog
import com.msmedia.player.ui.components.EmptyState
import com.msmedia.player.ui.components.GradientHero
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SheetHeaderWithClose
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.historyItemTypeLabel
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat

/**
 * Professional operations log. Every open of a file, folder, URL, or YouTube
 * item is recorded as an independent operation (never merged or overwritten),
 * ordered newest-to-oldest, formatted in 12-hour AM/PM time, with a dedicated
 * "Other operations for this item" viewer whenever an item has prior entries.
 */
@Composable
fun HistoryScreen(vm: PlayerViewModel, innerPadding: PaddingValues) {
    val settings = LocalAppSettings.current
    val actions = LocalAppActions.current
    var showClear by remember { mutableStateOf(false) }
    var inspectTarget by remember { mutableStateOf<HistoryOperation?>(null) }

    val operations = remember(settings.historyOperations) {
        settings.historyOperations.sortedByDescending { it.openedAt }
    }
    val operationsByUri = remember(operations) {
        operations.groupBy { it.uri }
    }
    val uniqueItemsCount = operationsByUri.size

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("history_title"),
                subtitle = str("history_count", operations.size),
                icon = AppIcons.History,
                onBack = { actions.navigateBack() },
                actions = {
                    if (operations.isNotEmpty()) {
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
            val overviewSummary = "${str("history_operations_overview")}: ${operations.size}"
            GradientHero {
                Row(
                    modifier = Modifier.clearAndSetSemantics { contentDescription = overviewSummary },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = str("history_operations_overview"),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = operations.size.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.History,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = Color.White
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
                        value = operations.size.toString(),
                        label = str("history_total_operations"),
                        hideFromTalkBack = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    HeroStat(
                        value = uniqueItemsCount.toString(),
                        label = str("history_media_count"),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        if (operations.isEmpty()) {
            item {
                EmptyState(
                    icon = AppIcons.History,
                    title = str("history_empty"),
                    hint = str("history_empty_hint")
                )
            }
        } else {
            item { SectionTitle(str("history_records")) }
            items(operations, key = { it.id.ifBlank { "${it.uri}_${it.openedAt}" } }) { op ->
                val sameItemOps = operationsByUri[op.uri].orEmpty()
                val otherCount = (sameItemOps.size - 1).coerceAtLeast(0)
                HistoryOperationCard(
                    operation = op,
                    otherOperationsCount = otherCount,
                    onOpen = {
                        vm.openHistoryOperation(op)
                        actions.requestTab(Tabs.PLAYER)
                    },
                    onShowOtherOperations = { inspectTarget = op },
                    onRemove = { vm.removeHistoryOperation(op.id) }
                )
            }
        }
    }

    val target = inspectTarget
    if (target != null) {
        val otherOps = HistoryOperationsLogic.otherOperationsFor(operations, target)
        val allForItem = HistoryOperationsLogic.allOperationsForUri(operations, target.uri)
        ItemOperationsSheet(
            target = target,
            otherOperations = otherOps,
            allOperations = allForItem,
            onOpen = { op ->
                inspectTarget = null
                vm.openHistoryOperation(op)
                actions.requestTab(Tabs.PLAYER)
            },
            onRemoveOperation = { id ->
                vm.removeHistoryOperation(id)
                if (id == target.id || allForItem.size <= 1) {
                    inspectTarget = null
                }
            },
            onDismiss = { inspectTarget = null }
        )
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
private fun HeroStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    hideFromTalkBack: Boolean = false
) {
    SurfaceCard(
        modifier = modifier.then(
            if (hideFromTalkBack) {
                Modifier.clearAndSetSemantics {}
            } else {
                Modifier.clearAndSetSemantics { contentDescription = "$label: $value" }
            }
        )
    ) {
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
private fun HistoryOperationCard(
    operation: HistoryOperation,
    otherOperationsCount: Int,
    onOpen: () -> Unit,
    onShowOtherOperations: () -> Unit,
    onRemove: () -> Unit
) {
    val icon = when (operation.itemType) {
        HistoryItemTypes.VIDEO -> AppIcons.Video
        HistoryItemTypes.FOLDER -> AppIcons.Folder
        HistoryItemTypes.URL -> AppIcons.Link
        HistoryItemTypes.YOUTUBE -> AppIcons.YouTube
        else -> AppIcons.Headphones
    }
    val typeLabel = historyItemTypeLabel(operation.itemType)
    val dateText = TimeFormat.formatOperationDate(operation.openedAt)
    val timeText = TimeFormat.formatOperationTime12h(
        timestampMs = operation.openedAt,
        amLabel = str("time_am"),
        pmLabel = str("time_pm")
    )

    SurfaceCard {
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
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = operation.displayTitle,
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
                    Tag(typeLabel)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (dateText.isNotBlank()) {
                Text(
                    text = "${str("history_date_label")}: $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (timeText.isNotBlank()) {
                Text(
                    text = "${str("history_time_label")}: $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        val openActionLabel = if (operation.itemType == HistoryItemTypes.FOLDER) str("open") else str("history_play")
        val openActionDesc = "$openActionLabel: ${operation.displayTitle}"
        val removeActionDesc = "${str("history_remove")}: ${operation.displayTitle}"
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onOpen,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = openActionDesc }
            ) {
                Icon(
                    if (operation.itemType == HistoryItemTypes.FOLDER) AppIcons.Folder else AppIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(openActionLabel, modifier = Modifier.clearAndSetSemantics {})
            }
            if (otherOperationsCount > 0) {
                OutlinedButton(
                    onClick = onShowOtherOperations,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        AppIcons.Clock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${str("other_operations_for_item")} ($otherOperationsCount)",
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(
                onClick = onRemove,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = removeActionDesc }
            ) {
                Icon(
                    AppIcons.Trash,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(str("history_remove"), modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}

@Composable
private fun ItemOperationsSheet(
    target: HistoryOperation,
    otherOperations: List<HistoryOperation>,
    allOperations: List<HistoryOperation>,
    onOpen: (HistoryOperation) -> Unit,
    onRemoveOperation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val am = str("time_am")
    val pm = str("time_pm")

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SheetHeaderWithClose(
                title = str("other_operations_for_item"),
                onDismiss = onDismiss
            )
            Text(
                text = target.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${historyItemTypeLabel(target.itemType)} · ${str("history_operations_total_for_item", allOperations.size)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()

            val listToShow = if (otherOperations.isNotEmpty()) allOperations else listOf(target)
            listToShow.forEachIndexed { index, op ->
                val dateText = TimeFormat.formatOperationDate(op.openedAt)
                val timeText = TimeFormat.formatOperationTime12h(op.openedAt, am, pm)
                val isCurrent = op.id == target.id
                val opNumber = listToShow.size - index
                val opContext = "#$opNumber, $dateText, $timeText"
                SurfaceCard(selected = isCurrent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "#$opNumber",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isCurrent) {
                                    Tag(str("history_current_operation"))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${str("history_date_label")}: $dateText",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${str("history_time_label")}: $timeText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        SmallIconButton(
                            icon = AppIcons.PlayArrow,
                            description = "${if (op.itemType == HistoryItemTypes.FOLDER) str("open") else str("history_play")}: $opContext",
                            onClick = { onOpen(op) }
                        )
                        SmallIconButton(
                            icon = AppIcons.Trash,
                            description = "${str("history_remove")}: $opContext",
                            onClick = { onRemoveOperation(op.id) }
                        )
                    }
                }
            }
        }
    }
}
