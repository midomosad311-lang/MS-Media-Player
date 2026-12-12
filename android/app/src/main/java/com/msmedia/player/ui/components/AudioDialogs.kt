package com.msmedia.player.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.msmedia.player.playback.EqState
import java.util.Locale

val EqualizerPresets = listOf(
    "flat", "normal", "classical", "dance", "folk",
    "heavy_metal", "hip_hop", "jazz", "pop", "rock", "custom"
)

@Composable
fun presetLabel(preset: String): String = str("eq_preset_$preset")

@Composable
fun EqualizerDialog(
    eq: EqState,
    onDismiss: () -> Unit,
    onApply: (enabled: Boolean, preset: String, levels: List<Int>?) -> Unit
) {
    var levels by remember(eq.bands) { mutableStateOf(eq.bands.map { it.levelMb }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("equalizer"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (!eq.available) {
                    Text(str("eq_unavailable"))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        str("playback_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    SwitchRow(
                        title = str("eq_enabled"),
                        checked = eq.enabled,
                        onCheckedChange = { enabled ->
                            onApply(enabled, eq.preset, levels)
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        str("eq_preset"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EqualizerPresets.forEach { preset ->
                            SelectableChip(
                                label = presetLabel(preset),
                                selected = eq.preset == preset,
                                role = Role.RadioButton,
                                onClick = {
                                    if (preset == "custom") {
                                        onApply(true, preset, levels)
                                    } else {
                                        onApply(true, preset, null)
                                    }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        str("eq_bands"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    eq.bands.forEachIndexed { index, band ->
                        val current = levels.getOrNull(index) ?: band.levelMb
                        LabeledSlider(
                            title = "\u2066" + frequencyLabel(band.frequencyHz) + "\u2069",
                            valueLabel = "\u2066" + String.format(
                                Locale.US,
                                "%+.1f dB",
                                current / 100f
                            ) + "\u2069",
                            value = current.toFloat(),
                            range = eq.minLevelMb.toFloat()..eq.maxLevelMb.toFloat(),
                            onValueChange = { value ->
                                val updated = levels.toMutableList()
                                while (updated.size <= index) updated.add(0)
                                updated[index] = value.toInt()
                                levels = updated
                            },
                            onValueChangeFinished = {
                                onApply(true, "custom", levels)
                            }
                        )
                    }
                    TextButton(
                        onClick = {
                            levels = eq.bands.map { 0 }
                            onApply(eq.enabled, "flat", null)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(str("reset_bands"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("close")) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioDelayDialog(
    currentMs: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var value by remember(currentMs) { mutableStateOf(currentMs.toFloat()) }
    val rounded = (value / 100f).toInt() * 100
    val stepLabel = "${formatSecondsShort(100)} ${str("seconds_short")}"
    val decreaseDesc = str("decrease_audio_delay", stepLabel)
    val increaseDesc = str("increase_audio_delay", stepLabel)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("audio_delay"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    str("audio_delay_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LabeledSlider(
                    title = str("offset_ms"),
                    valueLabel = "$rounded ${str("ms_short")}",
                    value = value,
                    range = -2000f..2000f,
                    steps = 39,
                    onValueChange = { value = it },
                    onValueChangeFinished = { onApply(rounded) }
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            value = 0f
                            onApply(0)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(str("reset")) }
                    TextButton(
                        onClick = {
                            value = (value - 100f).coerceAtLeast(-2000f)
                            onApply((value / 100f).toInt() * 100)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = decreaseDesc }
                    ) {
                        Text(
                            "−$stepLabel",
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    TextButton(
                        onClick = {
                            value = (value + 100f).coerceAtMost(2000f)
                            onApply((value / 100f).toInt() * 100)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = increaseDesc }
                    ) {
                        Text(
                            "+$stepLabel",
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(rounded)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(str("apply")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
        }
    )
}

private fun frequencyLabel(hz: Int): String {
    return when {
        hz <= 0 -> "—"
        hz >= 1000 -> "${hz / 1000} kHz"
        else -> "$hz Hz"
    }
}
