package com.msmedia.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min

/**
 * A small PCM delay line used to synchronise audio with video.
 *
 * Positive values delay the sound (a ring buffer is inserted in front of the
 * audio stream), negative values advance it by dropping the first frames.
 * Only 16-bit PCM is affected; other encodings pass through untouched.
 *
 * CRITICAL: Every direct [ByteBuffer] returned by this processor MUST use
 * [ByteOrder.nativeOrder]. Downstream Media3 processors (especially
 * [androidx.media3.common.audio.SonicAudioProcessor] used for playback speed
 * changes) call `asShortBuffer()` on our output buffer; leaving a direct
 * buffer in Java's default `BIG_ENDIAN` order byte-swaps every 16-bit PCM
 * sample and causes severe static distortion whenever speed != 1.0x.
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
    private var transferScratch: ByteArray = ByteArray(0)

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
        appliedDelayMs = requestedDelayMs
        rebuildDelayLine()
        configured = true
        return inputAudioFormat
    }

    override fun isActive(): Boolean = configured

    private fun rebuildDelayLine() {
        val delayFrames = if (appliedDelayMs > 0) {
            max(0L, appliedDelayMs.toLong() * sampleRate / 1000L)
        } else {
            0L
        }
        val size = (delayFrames * bytesPerFrame).toInt().coerceAtLeast(0)
        ring = if (size > 0) ByteArray(size) else ByteArray(0)
        writeIndex = 0
        skipRemainingBytes = if (appliedDelayMs < 0) {
            val frames = -appliedDelayMs.toLong() * sampleRate / 1000L
            (frames * bytesPerFrame).toInt().coerceAtLeast(0)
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

        val skip = min(skipRemainingBytes, inputBuffer.remaining())
        if (skip > 0) {
            inputBuffer.position(inputBuffer.position() + skip)
            skipRemainingBytes -= skip
        }

        val frames = inputBuffer.remaining() / bytesPerFrame
        val outputBytes = frames * bytesPerFrame
        if (outputBytes <= 0) {
            outputReady = false
            return
        }

        val out = ensureOutputCapacity(outputBytes)
        out.clear()

        if (ring.isEmpty()) {
            bulkCopy(inputBuffer, out, outputBytes)
        } else {
            processWithRingBuffer(inputBuffer, out, outputBytes)
        }
        out.flip()
        outputReady = out.hasRemaining()
    }

    private fun ensureOutputCapacity(requiredBytes: Int): ByteBuffer {
        if (outputBuffer.capacity() < requiredBytes) {
            outputBuffer = ByteBuffer.allocateDirect(requiredBytes).order(ByteOrder.nativeOrder())
        } else if (outputBuffer.order() != ByteOrder.nativeOrder()) {
            outputBuffer.order(ByteOrder.nativeOrder())
        }
        return outputBuffer
    }

    private fun bulkCopy(source: ByteBuffer, target: ByteBuffer, count: Int) {
        val originalLimit = source.limit()
        source.limit(source.position() + count)
        target.put(source)
        source.limit(originalLimit)
    }

    private fun processWithRingBuffer(source: ByteBuffer, target: ByteBuffer, totalBytes: Int) {
        if (transferScratch.size < totalBytes) {
            transferScratch = ByteArray(totalBytes)
        }
        source.get(transferScratch, 0, totalBytes)
        val ringLen = ring.size
        var srcOffset = 0
        var remaining = totalBytes
        while (remaining > 0) {
            val chunk = min(remaining, ringLen - writeIndex)
            target.put(ring, writeIndex, chunk)
            System.arraycopy(transferScratch, srcOffset, ring, writeIndex, chunk)
            writeIndex += chunk
            if (writeIndex >= ringLen) writeIndex = 0
            srcOffset += chunk
            remaining -= chunk
        }
    }

    override fun queueEndOfStream() {
        inputEnded = true
        if (configured && ring.isNotEmpty()) {
            val buffer = ByteBuffer.allocateDirect(ring.size).order(ByteOrder.nativeOrder())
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

    override fun flush(streamMetadata: AudioProcessor.StreamMetadata) {
        outputReady = false
        tailPending = false
        inputEnded = false
        tailBuffer = AudioProcessor.EMPTY_BUFFER
        if (configured && appliedDelayMs != requestedDelayMs) {
            appliedDelayMs = requestedDelayMs
            rebuildDelayLine()
            return
        }
        if (ring.isNotEmpty()) ring.fill(0)
        writeIndex = 0
        skipRemainingBytes = if (appliedDelayMs < 0) {
            val frames = -appliedDelayMs.toLong() * sampleRate / 1000L
            (frames * bytesPerFrame).toInt().coerceAtLeast(0)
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
        transferScratch = ByteArray(0)
        writeIndex = 0
        skipRemainingBytes = 0
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        outputReady = false
        tailBuffer = AudioProcessor.EMPTY_BUFFER
        tailPending = false
        inputEnded = false
    }
}
