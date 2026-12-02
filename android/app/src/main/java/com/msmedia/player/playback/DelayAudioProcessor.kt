package com.msmedia.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min

/**
 * A small PCM delay line used to synchronise audio with video.
 *
 * Positive values delay the sound (a ring buffer is inserted in front of the
 * audio stream), negative values advance it by dropping the first frames.
 * Only 16-bit PCM is affected; other encodings pass through untouched.
 */
@UnstableApi
class DelayAudioProcessor : AudioProcessor {

    @Volatile
    private var requestedDelayMs: Int = 0

    private var appliedDelayMs: Int = 0
    private var sampleRate: Int = 0
    private var channelCount: Int = 0
    private var bytesPerFrame: Int = 0
    private var configured: Boolean = false

    private var ring: ByteArray = ByteArray(0)
    private var writeIndex: Int = 0
    private var skipRemainingBytes: Int = 0

    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var outputReady: Boolean = false

    private var tailBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var tailPending: Boolean = false

    private var inputEnded: Boolean = false
    private var frameScratch: ByteArray = ByteArray(16)

    fun setDelayMs(delayMs: Int) {
        requestedDelayMs = delayMs.coerceIn(-2000, 2000)
    }

    fun currentDelayMs(): Int = requestedDelayMs

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            configured = false
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        channelCount = inputAudioFormat.channelCount
        bytesPerFrame = inputAudioFormat.bytesPerFrame.coerceAtLeast(2)
        frameScratch = ByteArray(bytesPerFrame)
        appliedDelayMs = requestedDelayMs
        rebuildDelayLine()
        configured = true
        return inputAudioFormat
    }

    override fun isActive(): Boolean = configured

    private fun rebuildDelayLine() {
        val delayFrames = if (appliedDelayMs > 0) {
            max(0, appliedDelayMs.toLong() * sampleRate / 1000L)
        } else {
            0L
        }
        val size = (delayFrames * bytesPerFrame).toInt()
        ring = if (size > 0) ByteArray(size) else ByteArray(0)
        writeIndex = 0
        skipRemainingBytes = if (appliedDelayMs < 0) {
            val frames = -appliedDelayMs.toLong() * sampleRate / 1000L
            (frames * bytesPerFrame).toInt()
        } else {
            0
        }
        outputReady = false
        tailPending = false
        inputEnded = false
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!configured || !inputBuffer.hasRemaining()) return
        if (appliedDelayMs != requestedDelayMs) {
            appliedDelayMs = requestedDelayMs
            rebuildDelayLine()
        }
        inputEnded = false
        tailPending = false

        var skip = min(skipRemainingBytes, inputBuffer.remaining())
        if (skip > 0) {
            inputBuffer.position(inputBuffer.position() + skip)
            skipRemainingBytes -= skip
        }

        val frames = inputBuffer.remaining() / bytesPerFrame
        val outputBytes = frames * bytesPerFrame
        if (outputBytes <= 0) {
            outputBuffer = AudioProcessor.EMPTY_BUFFER
            outputReady = false
            return
        }

        if (outputBuffer.capacity() < outputBytes) {
            outputBuffer = ByteBuffer.allocateDirect(outputBytes)
        }
        outputBuffer.clear()

        if (ring.isEmpty()) {
            copyBytes(inputBuffer, outputBuffer, outputBytes)
        } else {
            repeat(frames) {
                inputBuffer.get(frameScratch, 0, bytesPerFrame)
                outputBuffer.put(ring, writeIndex, bytesPerFrame)
                System.arraycopy(frameScratch, 0, ring, writeIndex, bytesPerFrame)
                writeIndex += bytesPerFrame
                if (writeIndex >= ring.size) writeIndex = 0
            }
        }
        outputBuffer.flip()
        outputReady = outputBuffer.hasRemaining()
    }

    private fun copyBytes(source: ByteBuffer, target: ByteBuffer, count: Int) {
        if (source.hasArray()) {
            target.put(source.array(), source.arrayOffset() + source.position(), count)
            source.position(source.position() + count)
        } else {
            var remaining = count
            while (remaining > 0) {
                val chunk = min(remaining, frameScratch.size)
                source.get(frameScratch, 0, chunk)
                target.put(frameScratch, 0, chunk)
                remaining -= chunk
            }
        }
    }

    override fun queueEndOfStream() {
        inputEnded = true
        if (configured && ring.isNotEmpty()) {
            val buffer = ByteBuffer.allocateDirect(ring.size)
            buffer.put(ring, writeIndex, ring.size - writeIndex)
            buffer.put(ring, 0, writeIndex)
            buffer.flip()
            tailBuffer = buffer
            tailPending = buffer.hasRemaining()
        } else {
            tailBuffer = AudioProcessor.EMPTY_BUFFER
            tailPending = false
        }
    }

    override fun getOutput(): ByteBuffer {
        if (outputReady) {
            outputReady = false
            return outputBuffer
        }
        if (tailPending) {
            tailPending = false
            return tailBuffer
        }
        return AudioProcessor.EMPTY_BUFFER
    }

    override fun isEnded(): Boolean {
        return inputEnded && !outputReady && !tailPending
    }

    override fun flush() {
        outputReady = false
        tailPending = false
        inputEnded = false
        tailBuffer = AudioProcessor.EMPTY_BUFFER
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        if (ring.isNotEmpty()) ring.fill(0)
        writeIndex = 0
        skipRemainingBytes = if (appliedDelayMs < 0) {
            val frames = -appliedDelayMs.toLong() * sampleRate / 1000L
            (frames * bytesPerFrame).toInt()
        } else {
            0
        }
    }

    override fun reset() {
        configured = false
        sampleRate = 0
        channelCount = 0
        bytesPerFrame = 0
        ring = ByteArray(0)
        writeIndex = 0
        skipRemainingBytes = 0
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        outputReady = false
        tailBuffer = AudioProcessor.EMPTY_BUFFER
        tailPending = false
        inputEnded = false
    }
}
