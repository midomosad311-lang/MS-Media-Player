package com.msmedia.player.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.util.TimeFormat

/**
 * Persistent compact controller shown above the bottom navigation on Home
 * and library screens while media is active.
 */
@Composable
fun MiniPlayer(
    state: PlayerUiState,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit
) {
    val current = state.current ?: return
    val playbackStateText = if (state.isPlaying) str("state_playing") else str("state_paused")
    val openLabel = "${str("mini_player")}: ${current.displayTitle}, $playbackStateText"
    val timeSummary = buildString {
        append(TimeFormat.formatTime(state.positionMs))
        if (state.durationMs > 0L) {
            append(" / ")
            append(TimeFormat.formatTime(state.durationMs))
        }
        if (state.isBuffering) {
            append(" · ")
            append(str("buffering"))
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            val fraction = if (state.durationMs > 0L) {
                (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val openAction = hapticClick(onOpen)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .accessibleClick(openLabel, openAction),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            if (state.showVideoControls) AppIcons.Video else AppIcons.Headphones,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            current.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            timeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.isBuffering) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SmallIconButton(
                    icon = if (state.isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                    description = if (state.isPlaying) str("pause") else str("play"),
                    onClick = onPlayPause
                )
                SmallIconButton(
                    icon = AppIcons.Next,
                    description = str("next"),
                    onClick = onNext
                )
                if (state.showVideoControls) {
                    SmallIconButton(
                        icon = AppIcons.Stop,
                        description = str("stop_playback"),
                        onClick = onStop
                    )
                }
            }
        }
    }
}
