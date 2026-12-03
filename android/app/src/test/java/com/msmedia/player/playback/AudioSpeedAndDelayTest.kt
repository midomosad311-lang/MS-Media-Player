package com.msmedia.player.playback

import androidx.annotation.OptIn as AndroidOptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Regression test suite for the playback-speed audio distortion fix.
 *
 * Feeds a pure 440 Hz stereo 16-bit PCM sine wave through the exact processor
 * chain wired in [PlaybackService]: [DelayAudioProcessor] followed by Media3's
 * [SonicAudioProcessor]. Before the native byte-order fix, any speed != 1.0x
 * caused SonicAudioProcessor to interpret little-endian PCM bytes as big-endian
 * shorts, turning clean audio into full-scale white-noise static.
 */
@AndroidOptIn(UnstableApi::class)
class AudioSpeedAndDelayTest {

    private val sampleRate = 44_100
    private val channels = 2
    private val format = AudioProcessor.AudioFormat(sampleRate, channels, C.ENCODING_PCM_16BIT)

    private fun generateStereoSinePcm(
        freqHz: Double = 440.0,
        durationMs: Int = 600,
        amplitude: Double = 14_000.0
    ): ByteArray {
        val frames = sampleRate * durationMs / 1000
        val buf = ByteBuffer.allocate(frames * channels * 2).order(ByteOrder.nativeOrder())
        for (i in 0 until frames) {
            val sample = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toInt().toShort()
            buf.putShort(sample) // Left
            buf.putShort(sample) // Right
        }
        return buf.array()
    }

    private fun runChain(
        pcmBytes: ByteArray,
        speed: Float,
        pitch: Float = 1.0f,
        delayMs: Int = 0,
        chunkSizeBytes: Int = 4096
    ): ShortArray {
        val delay = DelayAudioProcessor()
        delay.setDelayMs(delayMs)
        val sonic = SonicAudioProcessor()
        sonic.setSpeed(speed)
        sonic.setPitch(pitch)

        val fmtAfterDelay = delay.configure(format)
        sonic.configure(fmtAfterDelay)
        delay.flush(AudioProcessor.StreamMetadata.DEFAULT)
        sonic.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val collected = ArrayList<Short>(pcmBytes.size / 2)

        fun drainSonic() {
            while (true) {
                val out = sonic.output
                if (!out.hasRemaining()) break
                assertEquals(
                    "Sonic output must use native byte order",
                    ByteOrder.nativeOrder(),
                    out.order()
                )
                val shorts = out.asShortBuffer()
                val arr = ShortArray(shorts.remaining())
                shorts.get(arr)
                out.position(out.limit())
                for (s in arr) collected.add(s)
            }
        }

        fun forwardDelayOutput() {
            while (true) {
                val mid = delay.output
                if (!mid.hasRemaining()) break
                assertEquals(
                    "DelayAudioProcessor output MUST be in native byte order for SonicAudioProcessor",
                    ByteOrder.nativeOrder(),
                    mid.order()
                )
                if (sonic.isActive) {
                    while (mid.hasRemaining()) {
                        sonic.queueInput(mid)
                        drainSonic()
                    }
                } else {
                    val shorts = mid.asShortBuffer()
                    val arr = ShortArray(shorts.remaining())
                    shorts.get(arr)
                    mid.position(mid.limit())
                    for (s in arr) collected.add(s)
                }
            }
        }

        var offset = 0
        while (offset < pcmBytes.size) {
            val len = minOf(chunkSizeBytes, pcmBytes.size - offset)
            val input = ByteBuffer.allocateDirect(len).order(ByteOrder.nativeOrder())
            input.put(pcmBytes, offset, len)
            input.flip()
            delay.queueInput(input)
            forwardDelayOutput()
            offset += len
        }

        delay.queueEndOfStream()
        forwardDelayOutput()
        if (sonic.isActive) {
            sonic.queueEndOfStream()
            drainSonic()
        }

        return collected.toShortArray()
    }

    private fun analyzeLeftChannel(interleaved: ShortArray): SignalMetrics {
        // Trim first/last 10% to ignore filter edge transients and ring silence.
        val totalFrames = interleaved.size / channels
        val start = (totalFrames * 0.15).toInt()
        val end = (totalFrames * 0.85).toInt()
        var sumSq = 0.0
        var maxDelta = 0
        var sumAbsDelta = 0.0
        var zeroCrossings = 0
        var prev = interleaved[start * channels].toInt()
        var count = 0

        for (frame in (start + 1) until end) {
            val cur = interleaved[frame * channels].toInt()
            sumSq += cur.toDouble() * cur.toDouble()
            val delta = abs(cur - prev)
            if (delta > maxDelta) maxDelta = delta
            sumAbsDelta += delta
            if ((prev < 0 && cur >= 0) || (prev >= 0 && cur < 0)) {
                zeroCrossings++
            }
            prev = cur
            count++
        }

        val rms = if (count > 0) sqrt(sumSq / count) else 0.0
        val avgDelta = if (count > 0) sumAbsDelta / count else 0.0
        val durationSec = count.toDouble() / sampleRate
        val estimatedFreqHz = if (durationSec > 0) (zeroCrossings / 2.0) / durationSec else 0.0
        return SignalMetrics(
            rms = rms,
            maxSampleDelta = maxDelta,
            avgSampleDelta = avgDelta,
            estimatedFreqHz = estimatedFreqHz
        )
    }

    private data class SignalMetrics(
        val rms: Double,
        val maxSampleDelta: Int,
        val avgSampleDelta: Double,
        val estimatedFreqHz: Double
    )

    @Test
    fun allPlaybackSpeeds_produceCleanPitchPreservedWaveformWithoutStaticNoise() {
        val pcm = generateStereoSinePcm(freqHz = 440.0, durationMs = 700, amplitude = 14_000.0)
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

        for (speed in speeds) {
            val out = runChain(pcm, speed = speed, pitch = 1.0f, delayMs = 0)
            assertTrue("Output too short at speed $speed", out.size > 4000)

            // Verify approximate output duration scales with 1/speed.
            val expectedSamples = (pcm.size / 2) / speed
            val ratio = out.size / expectedSamples
            assertTrue(
                "Output length ratio $ratio out of expected bounds at speed $speed",
                ratio in 0.85f..1.15f
            )

            val m = analyzeLeftChannel(out)
            // Pure 440Hz sine (amp 14000) has RMS ~9900, avgDelta ~560, maxDelta ~878.
            // Byte-swapped static distortion produces avgDelta > 15,000 and estimatedFreqHz > 10,000 Hz!
            assertTrue(
                "RMS too low at ${speed}x: ${m.rms}",
                m.rms in 6_000.0..13_000.0
            )
            assertTrue(
                "Static/discontinuity detected at ${speed}x (avgDelta=${m.avgSampleDelta})",
                m.avgSampleDelta < 1_800.0
            )
            assertTrue(
                "Pitch not preserved / noise detected at ${speed}x (freq=${m.estimatedFreqHz} Hz)",
                m.estimatedFreqHz in 400.0..480.0
            )
        }
    }

    @Test
    fun repeatedSpeedTransitions_andReturnToNormalSpeed_stayClean() {
        val pcm = generateStereoSinePcm(freqHz = 440.0, durationMs = 500)
        val delay = DelayAudioProcessor()
        val sonic = SonicAudioProcessor()
        delay.configure(format)

        val sequence = listOf(1.0f, 1.5f, 0.5f, 2.0f, 0.75f, 1.25f, 1.0f)
        for (speed in sequence) {
            sonic.setSpeed(speed)
            sonic.setPitch(1.0f)
            sonic.configure(format)
            delay.flush(AudioProcessor.StreamMetadata.DEFAULT)
            sonic.flush(AudioProcessor.StreamMetadata.DEFAULT)

            val collected = ArrayList<Short>()
            val input = ByteBuffer.allocateDirect(pcm.size).order(ByteOrder.nativeOrder())
            input.put(pcm)
            input.flip()
            delay.queueInput(input)

            val mid = delay.output
            assertEquals(ByteOrder.nativeOrder(), mid.order())
            if (sonic.isActive) {
                while (mid.hasRemaining()) {
                    sonic.queueInput(mid)
                    while (true) {
                        val out = sonic.output
                        if (!out.hasRemaining()) break
                        val sb = out.asShortBuffer()
                        val arr = ShortArray(sb.remaining())
                        sb.get(arr)
                        out.position(out.limit())
                        for (s in arr) collected.add(s)
                    }
                }
                sonic.queueEndOfStream()
                while (true) {
                    val out = sonic.output
                    if (!out.hasRemaining()) break
                    val sb = out.asShortBuffer()
                    val arr = ShortArray(sb.remaining())
                    sb.get(arr)
                    out.position(out.limit())
                    for (s in arr) collected.add(s)
                }
            } else {
                val sb = mid.asShortBuffer()
                val arr = ShortArray(sb.remaining())
                sb.get(arr)
                for (s in arr) collected.add(s)
            }

            val m = analyzeLeftChannel(collected.toShortArray())
            assertTrue(
                "Corrupted audio after transition to ${speed}x: freq=${m.estimatedFreqHz}, avgDelta=${m.avgSampleDelta}",
                m.estimatedFreqHz in 400.0..480.0 && m.avgSampleDelta < 1_800.0
            )
        }
    }

    @Test
    fun delayPlusSpeedChange_maintainsNativeByteOrderAndCleanSignal() {
        val pcm = generateStereoSinePcm(freqHz = 440.0, durationMs = 800)
        for (delayMs in listOf(-30, 0, 40)) {
            val out = runChain(pcm, speed = 1.5f, pitch = 1.0f, delayMs = delayMs)
            val m = analyzeLeftChannel(out)
            assertTrue(
                "Corrupted signal for delay=${delayMs}ms at 1.5x: rms=${m.rms}, freq=${m.estimatedFreqHz}",
                m.rms in 6_000.0..13_000.0 && m.estimatedFreqHz in 400.0..480.0 && m.avgSampleDelta < 1_800.0
            )
        }
    }

    @Test
    fun endOfStreamTailBuffer_usesNativeByteOrder() {
        val delay = DelayAudioProcessor()
        delay.setDelayMs(10)
        delay.configure(format)
        val pcm = generateStereoSinePcm(durationMs = 50)
        val input = ByteBuffer.allocateDirect(pcm.size).order(ByteOrder.nativeOrder())
        input.put(pcm)
        input.flip()
        delay.queueInput(input)
        val first = delay.output
        assertEquals(ByteOrder.nativeOrder(), first.order())

        delay.queueEndOfStream()
        val tail = delay.output
        assertTrue(tail.hasRemaining())
        assertEquals(ByteOrder.nativeOrder(), tail.order())
    }
}
