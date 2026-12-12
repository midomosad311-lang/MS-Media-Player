package com.msmedia.player.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.util.TimeFormat

/**
 * Persistent compact controller docked cleanly above the bottom navigation
 * while media is loaded. Displays embedded artwork when available, live
 * progress, and accessible playback controls.
 */
@Composable
fun MiniPlayer(
    state: PlayerUiState,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    artwork: Bitmap? = null
) {
    val current = state.current ?: return
    val lang = LocalStrings.current.language
    val playbackStateText = if (state.isPlaying) str("state_playing") else str("state_paused")
    val spokenProgress = buildString {
        append(TimeFormat.spokenDuration(state.positionMs, lang))
        if (state.durationMs > 0L) {
            append(" / ")
            append(TimeFormat.spokenDuration(state.durationMs, lang))
        }
    }
    val openLabel = buildList {
        add("${str("mini_player")}: ${current.displayTitle}")
        if (state.artist.isNotBlank()) add(state.artist)
        add(playbackStateText)
        add(spokenProgress)
        if (state.isBuffering) add(str("buffering"))
    }.joinToString(", ")
    val timeSummary = buildString {
        if (state.artist.isNotBlank()) {
            append(state.artist)
            append(" · ")
        }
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val fraction = if (state.durationMs > 0L) {
                (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            LinearProgressIndicator(
                progress = { fraction },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clearAndSetSemantics {}
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (artwork != null) {
                            Image(
                                bitmap = artwork.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                if (state.showVideoControls) AppIcons.Video else AppIcons.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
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
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    SmallIconButton(
                        icon = if (state.isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                        description = if (state.isPlaying) str("pause") else str("play"),
                        stateDescription = playbackStateText,
                        onClick = onPlayPause
                    )
                }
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
