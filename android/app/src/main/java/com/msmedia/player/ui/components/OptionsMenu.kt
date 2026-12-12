package com.msmedia.player.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.util.TimeFormat

data class MoreOptionsCallbacks(
    val onBookmarks: () -> Unit,
    val onSleepTimer: () -> Unit,
    val onAbLoop: () -> Unit,
    val onShare: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onEqualizer: () -> Unit,
    val onAudioDelay: () -> Unit,
    val onTracks: () -> Unit,
    val onSubtitles: () -> Unit,
    val onAspectRatio: () -> Unit,
    val onFullscreen: () -> Unit,
    val onPictureInPicture: () -> Unit
)

/**
 * Material 3 ModalBottomSheet holding secondary player options.
 * Strictly filters options by media type: video-only and subtitle controls are
 * never displayed during audio-only playback, while bookmarks remain available
 * for both audio and video.
 */
@Composable
fun PlayerMoreOptionsSheet(
    state: PlayerUiState,
    isFavorite: Boolean,
    fullscreen: Boolean,
    callbacks: MoreOptionsCallbacks,
    onDismiss: () -> Unit
) {
    val isVideo = state.showVideoControls
    val lang = LocalStrings.current.language

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            SheetHeaderWithClose(
                title = str("more_options"),
                onDismiss = onDismiss,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Common controls (available for both audio and video)
            SheetSectionHeader(str("common_options"))
            SheetOptionRow(
                icon = AppIcons.Bookmark,
                title = str("bookmarks"),
                onClick = {
                    onDismiss()
                    callbacks.onBookmarks()
                }
            )
            val sleepRemMs = if (state.sleepActive) {
                (state.sleepEndsAt - System.currentTimeMillis()).coerceAtLeast(0L)
            } else 0L
            val sleepStatus = if (state.sleepActive) {
                TimeFormat.formatTime(sleepRemMs)
            } else {
                str("sleep_off")
            }
            val sleepSpokenStatus = if (state.sleepActive) {
                TimeFormat.spokenDuration(sleepRemMs, lang)
            } else {
                str("sleep_off")
            }
            SheetOptionRow(
                icon = AppIcons.Sleep,
                title = str("sleep_timer"),
                value = sleepStatus,
                spokenValue = sleepSpokenStatus,
                active = state.sleepActive,
                onClick = {
                    onDismiss()
                    callbacks.onSleepTimer()
                }
            )
            val abActive = state.abA > 0L || state.abB > 0L
            val abStatus = when {
                state.abA > 0L && state.abB > 0L ->
                    "${TimeFormat.formatTime(state.abA)} – ${TimeFormat.formatTime(state.abB)}"
                state.abA > 0L -> "${str("ab_point_a")}: ${TimeFormat.formatTime(state.abA)}"
                state.abB > 0L -> "${str("ab_point_b")}: ${TimeFormat.formatTime(state.abB)}"
                else -> str("state_off")
            }
            val abSpokenStatus = when {
                state.abA > 0L && state.abB > 0L -> str(
                    "ab_loop_active",
                    TimeFormat.spokenDuration(state.abA, lang),
                    TimeFormat.spokenDuration(state.abB, lang)
                )
                state.abA > 0L -> "${str("ab_point_a")}: ${TimeFormat.spokenDuration(state.abA, lang)}"
                state.abB > 0L -> "${str("ab_point_b")}: ${TimeFormat.spokenDuration(state.abB, lang)}"
                else -> str("state_off")
            }
            SheetOptionRow(
                icon = AppIcons.Repeat,
                title = str("ab_loop"),
                value = abStatus,
                spokenValue = abSpokenStatus,
                active = abActive,
                onClick = {
                    onDismiss()
                    callbacks.onAbLoop()
                }
            )
            SheetOptionRow(
                icon = if (isFavorite) AppIcons.HeartFilled else AppIcons.Heart,
                title = if (isFavorite) str("remove_favorite") else str("add_favorite"),
                active = isFavorite,
                onClick = {
                    onDismiss()
                    callbacks.onToggleFavorite()
                }
            )
            SheetOptionRow(
                icon = AppIcons.Shuffle,
                title = str("shuffle"),
                value = if (state.shuffle) str("on") else str("off"),
                active = state.shuffle,
                onClick = {
                    onDismiss()
                    callbacks.onToggleShuffle()
                }
            )
            val repeatValue = when (state.repeatMode) {
                Player.REPEAT_MODE_ONE -> str("repeat_one")
                Player.REPEAT_MODE_ALL -> str("repeat_all")
                else -> str("repeat_off")
            }
            SheetOptionRow(
                icon = AppIcons.Repeat,
                title = str("repeat"),
                value = repeatValue,
                active = state.repeatMode != Player.REPEAT_MODE_OFF,
                onClick = {
                    onDismiss()
                    callbacks.onCycleRepeat()
                }
            )
            SheetOptionRow(
                icon = AppIcons.Share,
                title = str("share"),
                onClick = {
                    onDismiss()
                    callbacks.onShare()
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            // Audio settings (available for both audio and video)
            SheetSectionHeader(str("audio_settings"))
            SheetOptionRow(
                icon = AppIcons.Equalizer,
                title = str("equalizer"),
                onClick = {
                    onDismiss()
                    callbacks.onEqualizer()
                }
            )
            SheetOptionRow(
                icon = AppIcons.Headphones,
                title = str("audio_delay"),
                onClick = {
                    onDismiss()
                    callbacks.onAudioDelay()
                }
            )
            SheetOptionRow(
                icon = AppIcons.Tracks,
                title = if (isVideo) str("tracks") else str("audio_track"),
                onClick = {
                    onDismiss()
                    callbacks.onTracks()
                }
            )

            // Video & Subtitle settings — strictly hidden for audio files
            if (isVideo) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                SheetSectionHeader(str("video_settings"))
                SheetOptionRow(
                    icon = AppIcons.Subtitles,
                    title = str("subtitles"),
                    value = if (state.subtitleCues.isNotEmpty()) state.subtitleName.ifBlank { str("subtitles_ready") } else null,
                    active = state.subtitleCues.isNotEmpty() || state.hasSubtitleTracks,
                    onClick = {
                        onDismiss()
                        callbacks.onSubtitles()
                    }
                )
                SheetOptionRow(
                    icon = AppIcons.Aspect,
                    title = str("video_aspect"),
                    onClick = {
                        onDismiss()
                        callbacks.onAspectRatio()
                    }
                )
                SheetOptionRow(
                    icon = if (fullscreen) AppIcons.FullscreenExit else AppIcons.Fullscreen,
                    title = if (fullscreen) str("exit_fullscreen") else str("fullscreen"),
                    active = fullscreen,
                    onClick = {
                        onDismiss()
                        callbacks.onFullscreen()
                    }
                )
                SheetOptionRow(
                    icon = AppIcons.PictureInPicture,
                    title = str("enter_pip"),
                    onClick = {
                        onDismiss()
                        callbacks.onPictureInPicture()
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(top = 4.dp, bottom = 6.dp)
            .semantics { heading() }
    )
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    title: String,
    value: String? = null,
    spokenValue: String? = null,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val clickAction = hapticClick(onClick)
    val largeFont = LocalDensity.current.fontScale >= 1.45f
    val announcedValue = spokenValue ?: value
    val accessibilityLabel = if (!announcedValue.isNullOrBlank()) "$title: $announcedValue" else title
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .accessibleClick(
                label = accessibilityLabel,
                action = clickAction,
                selected = if (active) true else null
            )
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (largeFont && !value.isNullOrBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!largeFont && !value.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (active) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
