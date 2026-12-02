package com.msmedia.player.playback

import android.media.audiofx.Equalizer
import com.msmedia.player.data.EqualizerSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBand(
    val index: Int,
    val frequencyHz: Int,
    val levelMb: Int
)

data class EqState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val preset: String = "flat",
    val bands: List<EqBand> = emptyList(),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val presetNames: List<String> = emptyList()
)

/**
 * Bridge between the playback service (which owns the audio session) and the
 * Compose UI.  Both run in the same process, so a state flow is the lightest
 * way to expose live equalizer information.
 */
object EqBridge {
    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    internal fun publish(value: EqState) {
        _state.value = value
    }
}

/**
 * Wraps Android's platform [Equalizer] and keeps it attached to the current
 * ExoPlayer audio session.  Every operation is defensive: some devices expose
 * broken or partial equalizer implementations.
 */
class EqualizerController {

    private var equalizer: Equalizer? = null
    private var audioSessionId: Int = 0
    private var lastSettings: EqualizerSettings = EqualizerSettings()
    private var lastBandLevels: Map<Int, Int> = emptyMap()

    fun apply(settings: EqualizerSettings) {
        lastSettings = settings
        lastBandLevels = settings.customLevels.mapIndexedNotNull { index, value ->
            if (value.isFinite()) index to (value * 100f).toInt() else null
        }.toMap()
        equalizer?.let { eq ->
            try {
                eq.enabled = settings.enabled
                if (settings.preset != "custom") {
                    applyPresetInternal(eq, settings.preset)
                } else if (lastBandLevels.isNotEmpty()) {
                    lastBandLevels.forEach { (index, level) ->
                        if (index < eq.numberOfBands) {
                            eq.setBandLevel(index.toShort(), level.coerceIn(
                                eq.bandLevelRange[0].toInt(),
                                eq.bandLevelRange[1].toInt()
                            ).toShort())
                        }
                    }
                }
            } catch (_: Throwable) {
                // Keep the previous state if the device rejects the change.
            }
            publish(eq)
        }
    }

    fun attach(sessionId: Int) {
        if (sessionId == 0 || sessionId == audioSessionId) return
        audioSessionId = sessionId
        releaseEqualizer()
        try {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            eq.enabled = lastSettings.enabled
            if (lastSettings.preset != "custom") {
                applyPresetInternal(eq, lastSettings.preset)
            } else if (lastBandLevels.isNotEmpty()) {
                lastBandLevels.forEach { (index, level) ->
                    if (index < eq.numberOfBands) {
                        eq.setBandLevel(
                            index.toShort(),
                            level.coerceIn(eq.bandLevelRange[0].toInt(), eq.bandLevelRange[1].toInt()).toShort()
                        )
                    }
                }
            }
            publish(eq)
        } catch (_: Throwable) {
            equalizer = null
            EqBridge.publish(EqState(available = false))
        }
    }

    fun detach() {
        releaseEqualizer()
        audioSessionId = 0
        EqBridge.publish(EqState(available = false))
    }

    fun setEnabled(enabled: Boolean) {
        lastSettings = lastSettings.copy(enabled = enabled)
        try {
            equalizer?.enabled = enabled
        } catch (_: Throwable) {
        }
        equalizer?.let { publish(it) }
    }

    fun setPreset(preset: String) {
        lastSettings = lastSettings.copy(preset = preset)
        val eq = equalizer ?: run {
            EqBridge.publish(EqBridge.state.value.copy(preset = preset))
            return
        }
        try {
            if (preset == "custom") {
                // Keep the current band levels; they become the custom curve.
            } else {
                applyPresetInternal(eq, preset)
            }
        } catch (_: Throwable) {
        }
        publish(eq)
    }

    fun setBandLevel(index: Int, levelMb: Int) {
        val eq = equalizer ?: return
        try {
            if (index < 0 || index >= eq.numberOfBands) return
            val clamped = levelMb.coerceIn(
                eq.bandLevelRange[0].toInt(),
                eq.bandLevelRange[1].toInt()
            )
            eq.setBandLevel(index.toShort(), clamped.toShort())
            lastBandLevels = lastBandLevels + (index to clamped)
            lastSettings = lastSettings.copy(preset = "custom")
            publish(eq)
        } catch (_: Throwable) {
        }
    }

    fun resetBands() {
        val eq = equalizer ?: return
        try {
            eq.numberOfBands.let { count ->
                for (i in 0 until count) {
                    eq.setBandLevel(i.toShort(), 0)
                }
            }
            lastBandLevels = emptyMap()
            lastSettings = lastSettings.copy(preset = "flat", customLevels = emptyList())
            publish(eq)
        } catch (_: Throwable) {
        }
    }

    fun refresh() {
        equalizer?.let { publish(it) }
    }

    private fun applyPresetInternal(eq: Equalizer, preset: String) {
        if (preset == "flat") {
            for (i in 0 until eq.numberOfBands) {
                eq.setBandLevel(i.toShort(), 0)
            }
            return
        }
        val index = findPresetIndex(eq, preset)
        if (index >= 0) {
            runCatching { eq.usePreset(index.toShort()) }
        }
    }

    private fun findPresetIndex(eq: Equalizer, preset: String): Int {
        val wanted = normalizePreset(preset)
        for (i in 0 until eq.numberOfPresets) {
            val name = try {
                eq.getPresetName(i.toShort())
            } catch (_: Throwable) {
                ""
            }
            if (normalizePreset(name) == wanted) return i
        }
        return -1
    }

    private fun normalizePreset(name: String): String {
        val cleaned = buildString {
            for (ch in name.lowercase()) {
                when {
                    ch == '_' || ch == '-' -> append(' ')
                    ch.isLetterOrDigit() || ch == ' ' -> append(ch)
                }
            }
        }
        return cleaned.replace(Regex(" +"), " ").trim()
    }

    private fun publish(eq: Equalizer) {
        try {
            val count = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val bands = (0 until count).map { index ->
                EqBand(
                    index = index,
                    frequencyHz = try {
                        eq.getCenterFreq(index.toShort()) / 1000
                    } catch (_: Throwable) {
                        0
                    },
                    levelMb = try {
                        eq.getBandLevel(index.toShort()).toInt()
                    } catch (_: Throwable) {
                        0
                    }
                )
            }
            val presets = (0 until eq.numberOfPresets.toInt()).mapNotNull { index ->
                try {
                    eq.getPresetName(index.toShort())
                } catch (_: Throwable) {
                    null
                }
            }
            EqBridge.publish(
                EqState(
                    available = count > 0,
                    enabled = try { eq.enabled } catch (_: Throwable) { false },
                    preset = lastSettings.preset,
                    bands = bands,
                    minLevelMb = range[0].toInt(),
                    maxLevelMb = range[1].toInt(),
                    presetNames = presets
                )
            )
        } catch (_: Throwable) {
            EqBridge.publish(EqState(available = false))
        }
    }

    private fun releaseEqualizer() {
        try {
            equalizer?.enabled = false
        } catch (_: Throwable) {
        }
        try {
            equalizer?.release()
        } catch (_: Throwable) {
        }
        equalizer = null
    }
}
