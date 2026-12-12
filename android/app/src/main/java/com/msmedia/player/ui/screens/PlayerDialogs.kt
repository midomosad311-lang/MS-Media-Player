package com.msmedia.player.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.msmedia.player.data.Bookmark
import com.msmedia.player.data.SleepTimerSettings
import com.msmedia.player.data.SubtitleSettings
import com.msmedia.player.data.SubtitleSyncModes
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.playback.PlayerUiState
import com.msmedia.player.playback.PlayerViewModel
import com.msmedia.player.subtitles.SubtitleExportFormat
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.BackgroundPalette
import com.msmedia.player.ui.components.ChoiceDialog
import com.msmedia.player.ui.components.ChoiceOption
import com.msmedia.player.ui.components.ColorPalette
import com.msmedia.player.ui.components.InputDialog
import com.msmedia.player.ui.components.LabeledSlider
import com.msmedia.player.ui.components.PaletteDialog
import com.msmedia.player.ui.components.SelectableChip
import com.msmedia.player.ui.components.SmallIconButton
import com.msmedia.player.ui.components.SwitchRow
import com.msmedia.player.ui.components.accessibleClick
import com.msmedia.player.ui.components.formatSecondsShort
import com.msmedia.player.ui.components.hapticClick
import com.msmedia.player.ui.components.itemsCountLabel
import com.msmedia.player.ui.components.localizedColorName
import com.msmedia.player.ui.components.offsetLabel
import com.msmedia.player.ui.components.parseColor
import com.msmedia.player.ui.components.str
import com.msmedia.player.util.TimeFormat
import kotlin.math.roundToInt

@Composable
internal fun SleepTimerDialog(
    state: PlayerUiState,
    sleep: SleepTimerSettings,
    onDismiss: () -> Unit,
    onOptionsChange: (Boolean, Int, Boolean) -> Unit,
    onSet: (minutes: Int, fadeEnabled: Boolean, fadeSeconds: Int, stopAfterCurrent: Boolean) -> Unit
) {
    var customMinutes by remember { mutableStateOf("") }
    var fadeEnabled by remember(sleep.fadeEnabled) { mutableStateOf(sleep.fadeEnabled) }
    var fadeSeconds by remember(sleep.fadeSeconds) { mutableStateOf(sleep.fadeSeconds.toFloat()) }
    var stopAfterCurrent by remember(sleep.stopAfterCurrent) {
        mutableStateOf(sleep.stopAfterCurrent)
    }
    fun apply(minutes: Int) {
        onSet(minutes, fadeEnabled, fadeSeconds.roundToInt(), stopAfterCurrent)
    }
    val lang = LocalStrings.current.language
    val remaining = if (state.sleepEndsAt > 0) {
        (state.sleepEndsAt - System.currentTimeMillis()).coerceAtLeast(0L)
    } else {
        0L
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("sleep_timer"), modifier = Modifier.semantics { heading() }) },
        text = {
            val largeFont = LocalDensity.current.fontScale >= 1.5f
            Column(
                Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (remaining > 0) {
                    val spokenRem = str("sleep_remaining", TimeFormat.spokenDuration(remaining, lang))
                    Text(
                        str("sleep_remaining", TimeFormat.formatTime(remaining)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = spokenRem }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectableChip(
                        label = str("sleep_off"),
                        selected = !state.sleepActive,
                        role = Role.RadioButton,
                        onClick = {
                            apply(0)
                            onDismiss()
                        }
                    )
                    listOf(15, 30, 45, 60, 90).forEach { minutes ->
                        SelectableChip(
                            label = str("sleep_$minutes").ifBlank { "$minutes min" },
                            selected = state.sleepActive && state.sleepMinutes == minutes,
                            role = Role.RadioButton,
                            onClick = {
                                apply(minutes)
                                onDismiss()
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (largeFont) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text(str("sleep_minutes_hint")) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val minutes = customMinutes.toIntOrNull()?.coerceIn(1, 1440)
                                if (minutes != null) {
                                    apply(minutes)
                                    onDismiss()
                                }
                            },
                            enabled = customMinutes.toIntOrNull() != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) { Text(str("apply")) }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text(str("sleep_minutes_hint")) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val minutes = customMinutes.toIntOrNull()?.coerceIn(1, 1440)
                                if (minutes != null) {
                                    apply(minutes)
                                    onDismiss()
                                }
                            },
                            enabled = customMinutes.toIntOrNull() != null,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(str("apply")) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    str("sleep_advanced"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                SwitchRow(
                    title = str("sleep_fade"),
                    subtitle = str("sleep_fade_hint"),
                    checked = fadeEnabled,
                    onCheckedChange = {
                        fadeEnabled = it
                        onOptionsChange(it, fadeSeconds.roundToInt(), stopAfterCurrent)
                    }
                )
                if (fadeEnabled) {
                    LabeledSlider(
                        title = str("sleep_fade_seconds"),
                        valueLabel = "${fadeSeconds.roundToInt()} ${str("seconds_short")}",
                        value = fadeSeconds,
                        range = 0f..60f,
                        steps = 11,
                        onValueChange = {
                            fadeSeconds = (it / 5f).roundToInt() * 5f
                        },
                        onValueChangeFinished = {
                            onOptionsChange(
                                fadeEnabled,
                                fadeSeconds.roundToInt(),
                                stopAfterCurrent
                            )
                        }
                    )
                }
                SwitchRow(
                    title = str("sleep_stop_after_current"),
                    checked = stopAfterCurrent,
                    onCheckedChange = {
                        stopAfterCurrent = it
                        onOptionsChange(fadeEnabled, fadeSeconds.roundToInt(), it)
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("close")) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubtitlesDialog(
    vm: PlayerViewModel,
    state: PlayerUiState,
    subtitle: SubtitleSettings,
    onDismiss: () -> Unit,
    onPick: () -> Unit,
    onExport: (SubtitleExportFormat, String) -> Unit
) {
    var showTextPalette by remember { mutableStateOf(false) }
    var showBackgroundPalette by remember { mutableStateOf(false) }
    var showSyncChoice by remember { mutableStateOf(false) }
    var showEncodingChoice by remember { mutableStateOf(false) }
    var offsetDraft by remember(subtitle.offsetMs) { mutableStateOf(subtitle.offsetMs) }
    val stepLabel = "${formatSecondsShort(100)} ${str("seconds_short")}"
    val decreaseOffsetDesc = str("decrease_subtitle_offset", stepLabel)
    val increaseOffsetDesc = str("increase_subtitle_offset", stepLabel)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("subtitles"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (state.subtitleCues.isEmpty()) {
                    Text(
                        if (state.hasSubtitleTracks) {
                            str("embedded_subtitles_available")
                        } else {
                            str("no_subtitle_selected")
                        }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                state.subtitleName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                str("subtitles_ready") +
                                    " · " + itemsCountLabel(state.subtitleCues.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { vm.clearSubtitle() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(str("clear"))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                SwitchRow(
                    title = str("subtitles_enabled"),
                    checked = subtitle.enabled,
                    onCheckedChange = { vm.setSubtitleEnabled(it) }
                )
                SwitchRow(
                    title = str("auto_load_subtitles"),
                    checked = subtitle.autoLoad,
                    onCheckedChange = { vm.setSubtitleAutoLoad(it) }
                )
                SwitchRow(
                    title = str("tts_enabled"),
                    subtitle = str("tts_hint"),
                    checked = subtitle.ttsEnabled,
                    onCheckedChange = { vm.setSubtitleTtsEnabled(it) }
                )
                if (subtitle.ttsEnabled) {
                    SwitchRow(
                        title = str("tts_mute_media_audio"),
                        subtitle = str("tts_mute_media_audio_hint"),
                        checked = subtitle.ttsMuteMediaAudio,
                        onCheckedChange = { vm.setSubtitleTtsMuteMediaAudio(it) }
                    )
                    LabeledSlider(
                        title = str("tts_rate"),
                        valueLabel = TimeFormat.formatSpeed(subtitle.ttsRate),
                        value = subtitle.ttsRate,
                        range = 0.5f..2.0f,
                        steps = 5,
                        onValueChange = { vm.setSubtitleTtsRate(it) }
                    )
                    LabeledSlider(
                        title = str("tts_volume"),
                        valueLabel = "${(subtitle.ttsVolume * 100).roundToInt()}%",
                        value = subtitle.ttsVolume,
                        range = 0f..1f,
                        steps = 9,
                        onValueChange = { vm.setSubtitleTtsVolume(it) }
                    )
                    TextButton(
                        onClick = { vm.testSubtitleTts() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(str("tts_test"))
                    }
                    Text(
                        str("tts_reading_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LabeledSlider(
                    title = str("subtitle_offset"),
                    valueLabel = offsetLabel(offsetDraft),
                    value = offsetDraft.toFloat(),
                    range = -10_000f..10_000f,
                    steps = 199,
                    onValueChange = { offsetDraft = Math.round(it / 100f) * 100L },
                    onValueChangeFinished = { vm.setSubtitleOffset(offsetDraft) }
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            offsetDraft = (offsetDraft - 100).coerceIn(-10_000L, 10_000L)
                            vm.setSubtitleOffset(offsetDraft)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = decreaseOffsetDesc }
                    ) {
                        Text(
                            "−$stepLabel",
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    TextButton(
                        onClick = {
                            offsetDraft = (offsetDraft + 100).coerceIn(-10_000L, 10_000L)
                            vm.setSubtitleOffset(offsetDraft)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = increaseOffsetDesc }
                    ) {
                        Text(
                            "+$stepLabel",
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    TextButton(
                        onClick = {
                            offsetDraft = 0L
                            vm.setSubtitleOffset(0L)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(str("reset")) }
                }

                LabeledSlider(
                    title = str("subtitle_font_size"),
                    valueLabel = "${(subtitle.fontScale * 100).toInt()}%",
                    value = subtitle.fontScale,
                    range = 0.6f..2.2f,
                    onValueChange = { vm.setSubtitleFontScale(it) }
                )

                val openTextPalette = hapticClick { showTextPalette = true }
                val textColorName = localizedColorName(subtitle.textColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .accessibleClick("${str("subtitle_color")}: $textColorName", openTextPalette)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        str("subtitle_color"),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Surface(
                        color = parseColor(subtitle.textColor),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(28.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {}
                }
                val openBgPalette = hapticClick { showBackgroundPalette = true }
                val bgColorName = localizedColorName(subtitle.backgroundColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .accessibleClick("${str("subtitle_background")}: $bgColorName", openBgPalette)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        str("subtitle_background"),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Surface(
                        color = parseColor(subtitle.backgroundColor, Color.Transparent),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(28.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {}
                }

                TextButton(
                    onClick = { showSyncChoice = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        "${str("subtitle_sync_mode")}: " +
                            if (subtitle.syncMode == SubtitleSyncModes.PARAGRAPH) {
                                str("sync_paragraph")
                            } else {
                                str("sync_real_time")
                            }
                    )
                }
                TextButton(
                    onClick = { showEncodingChoice = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("${str("subtitle_encoding")}: ${subtitle.encoding}")
                }

                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onPick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(AppIcons.Subtitles, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(str("add_subtitle"))
                }

                if (state.subtitleCues.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        str("export_subtitles"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SubtitleExportFormat.entries.forEach { format ->
                            val exportLabel = when (format) {
                                SubtitleExportFormat.TXT -> str("export_txt")
                                SubtitleExportFormat.SRT -> str("export_srt")
                                SubtitleExportFormat.DOCX -> str("export_docx")
                                SubtitleExportFormat.PDF -> str("export_pdf")
                            }
                            SelectableChip(
                                label = exportLabel,
                                selected = false,
                                onClick = {
                                    val base = state.subtitleName.ifBlank {
                                        state.current?.displayTitle ?: "subtitles"
                                    }
                                    onExport(format, base)
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("close")) }
        }
    )

    if (showTextPalette) {
        PaletteDialog(
            title = str("subtitle_color"),
            selected = subtitle.textColor,
            palette = ColorPalette,
            onSelect = { vm.setSubtitleTextColor(it) },
            onDismiss = { showTextPalette = false }
        )
    }
    if (showBackgroundPalette) {
        PaletteDialog(
            title = str("subtitle_background"),
            selected = subtitle.backgroundColor,
            palette = BackgroundPalette,
            onSelect = { vm.setSubtitleBackgroundColor(it) },
            onDismiss = { showBackgroundPalette = false }
        )
    }
    if (showSyncChoice) {
        ChoiceDialog(
            title = str("subtitle_sync_mode"),
            options = listOf(
                ChoiceOption(SubtitleSyncModes.REAL_TIME, str("sync_real_time")),
                ChoiceOption(SubtitleSyncModes.PARAGRAPH, str("sync_paragraph"))
            ),
            selected = subtitle.syncMode,
            onSelect = { vm.setSubtitleSyncMode(it) },
            onDismiss = { showSyncChoice = false }
        )
    }
    if (showEncodingChoice) {
        val encodings = listOf("UTF-8", "UTF-16", "windows-1256", "windows-1252", "ISO-8859-1")
        ChoiceDialog(
            title = str("subtitle_encoding"),
            options = encodings.map { ChoiceOption(it, it) },
            selected = subtitle.encoding,
            onSelect = { vm.setSubtitleEncoding(it) },
            onDismiss = { showEncodingChoice = false }
        )
    }
}

@Composable
internal fun BookmarksDialog(
    vm: PlayerViewModel,
    state: PlayerUiState,
    bookmarks: List<Bookmark>,
    onDismiss: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Bookmark?>(null) }
    val lang = LocalStrings.current.language

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("bookmarks"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val spokenPos = "${str("now_playing")}: ${TimeFormat.spokenDuration(state.positionMs, lang)}"
                Text(
                    "${str("now_playing")}: ${TimeFormat.formatTime(state.positionMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = spokenPos }
                )
                TextButton(
                    onClick = { showAdd = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(str("add_bookmark"))
                }
                if (bookmarks.isEmpty()) {
                    Text(
                        str("no_bookmarks"),
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    bookmarks.forEach { bookmark ->
                        val spokenBookmarkTime = TimeFormat.spokenDuration(bookmark.positionMs, lang)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                bookmark.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                TimeFormat.formatTime(bookmark.positionMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clearAndSetSemantics { contentDescription = spokenBookmarkTime }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SmallIconButton(
                                    icon = AppIcons.PlayArrow,
                                    description = "${str("jump_to")}: ${bookmark.name}, $spokenBookmarkTime",
                                    onClick = {
                                        vm.seekTo(bookmark.positionMs)
                                        onDismiss()
                                    }
                                )
                                SmallIconButton(
                                    icon = Icons.Default.Edit,
                                    description = "${str("rename_bookmark")}: ${bookmark.name}",
                                    onClick = { renameTarget = bookmark }
                                )
                                SmallIconButton(
                                    icon = Icons.Default.Delete,
                                    description = "${str("delete_bookmark")}: ${bookmark.name}",
                                    onClick = { vm.deleteBookmark(bookmark.id) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("close")) }
        }
    )

    if (showAdd) {
        InputDialog(
            title = str("add_bookmark"),
            initialValue = TimeFormat.formatTime(state.positionMs),
            label = str("bookmark_name"),
            onConfirm = {
                vm.addBookmark(it)
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }

    renameTarget?.let { bookmark ->
        InputDialog(
            title = str("rename_bookmark"),
            initialValue = bookmark.name,
            label = str("bookmark_name"),
            onConfirm = {
                vm.renameBookmark(bookmark.id, it)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }
}

@Composable
internal fun TracksDialog(
    state: PlayerUiState,
    showVideo: Boolean,
    onAudioSelected: (String) -> Unit,
    onVideoSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("tracks"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    str("audio_track"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                if (state.audioTracks.isEmpty()) {
                    Text(
                        str("unknown"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.audioTracks.forEach { track ->
                        TrackRow(
                            label = if (track.key == "auto") str("auto") else track.label,
                            selected = track.selected,
                            onClick = { onAudioSelected(track.key) }
                        )
                    }
                }
                if (showVideo) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        str("video_track"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (state.videoTracks.isEmpty()) {
                        Text(
                            str("unknown"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.videoTracks.forEach { track ->
                            TrackRow(
                                label = if (track.key == "auto") str("auto") else track.label,
                                selected = track.selected,
                                onClick = { onVideoSelected(track.key) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("close")) }
        }
    )
}

@Composable
private fun TrackRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun AbLoopDialog(
    state: PlayerUiState,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalStrings.current.language
    val pointALabel = str("ab_point_a")
    val pointBLabel = str("ab_point_b")
    val notSetLabel = str("ab_not_set")
    val hasA = state.abA > 0L
    val hasB = state.abB > 0L
    val pointADisplay = if (hasA) TimeFormat.formatTime(state.abA) else notSetLabel
    val pointBDisplay = if (hasB) TimeFormat.formatTime(state.abB) else notSetLabel
    val pointASpoken = "$pointALabel: " + if (hasA) TimeFormat.spokenDuration(state.abA, lang) else notSetLabel
    val pointBSpoken = "$pointBLabel: " + if (hasB) TimeFormat.spokenDuration(state.abB, lang) else notSetLabel

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("ab_loop"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "$pointALabel: $pointADisplay",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = pointASpoken }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "$pointBLabel: $pointBDisplay",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = pointBSpoken }
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSetA,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) { Text(str("set_a")) }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onSetB,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) { Text(str("set_b")) }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onClear,
                    enabled = hasA || hasB,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) { Text(str("clear_ab")) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("close")) }
        }
    )
}
