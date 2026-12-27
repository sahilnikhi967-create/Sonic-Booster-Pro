package com.sonic.booster.pro.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class AudioTelemetrySnapshot(
    val spectrumLevels: List<Float> = List(24) { 0f },
    val waveformSamples: List<Float> = List(32) { 0f },
    val bassEnergy: Float = 0f,
    val timestampMs: Long = 0L
)

/**
 * Pass-through Media3 AudioProcessor that taps decoded PCM samples directly from ExoPlayer
 * to drive real-time spectrum, waveform, and bass-pulse visualization with ZERO microphone permission.
 */
@OptIn(UnstableApi::class)
class PcmTelemetryAudioProcessor : BaseAudioProcessor() {

    private val snapshotRef = AtomicReference(AudioTelemetrySnapshot())
    private val spectrumSize = 24
    private val waveformSize = 32
    private val analysisWindow = 128

    private val sampleBuffer = FloatArray(analysisWindow)
    private var sampleWriteIdx = 0
    private var smoothSpectrum = FloatArray(spectrumSize)
    private var smoothBass = 0f
    private var lastEmitMs = 0L

    // Log-spaced normalized frequencies for DFT/Goertzel bins (fraction of Nyquist)
    private val binFrequencies = FloatArray(spectrumSize) { idx ->
        val t = idx.toFloat() / (spectrumSize - 1).coerceAtLeast(1)
        // Map roughly 40 Hz to 14 kHz at 44.1/48 kHz
        val hz = 45f * Math.pow(320.0, t.toDouble()).toFloat()
        hz
    }

    val latestSnapshot: AudioTelemetrySnapshot
        get() = snapshotRef.get()

    fun resetTelemetry() {
        smoothSpectrum.fill(0f)
        smoothBass = 0f
        snapshotRef.set(AudioTelemetrySnapshot())
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount > 0) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val readView = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val bytesPerFrame = channels * 2
        val frameCount = remaining / bytesPerFrame
        if (frameCount <= 0) return

        val stride = (frameCount / 64).coerceAtLeast(1)
        var frameIdx = 0
        while (frameIdx < frameCount) {
            val bytePos = readView.position() + frameIdx * bytesPerFrame
            if (bytePos + 1 < readView.limit()) {
                val pcm = readView.getShort(bytePos).toFloat() / 32768f
                sampleBuffer[sampleWriteIdx] = pcm
                sampleWriteIdx = (sampleWriteIdx + 1) % analysisWindow
            }
            frameIdx += stride
        }

        val now = System.currentTimeMillis()
        if (now - lastEmitMs >= 32L) {
            lastEmitMs = now
            computeSnapshot(sampleRate, now)
        }
    }

    private fun computeSnapshot(sampleRate: Int, nowMs: Long) {
        val ordered = FloatArray(analysisWindow)
        for (i in 0 until analysisWindow) {
            ordered[i] = sampleBuffer[(sampleWriteIdx + i) % analysisWindow]
        }

        val waveform = List(waveformSize) { idx ->
            val srcIdx = (idx * analysisWindow / waveformSize).coerceIn(0, analysisWindow - 1)
            ordered[srcIdx].coerceIn(-1f, 1f)
        }

        // Hann-windowed Goertzel magnitudes across the 24 display bins
        val spectrum = MutableList(spectrumSize) { 0f }
        var bassAccum = 0f
        for (bin in 0 until spectrumSize) {
            val freq = binFrequencies[bin].coerceAtMost(sampleRate * 0.45f)
            val omega = (2.0 * PI * freq / sampleRate).toFloat()
            val coeff = 2f * cos(omega)
            var s0 = 0f
            var s1 = 0f
            var s2 = 0f
            for (n in 0 until analysisWindow) {
                val window = 0.5f * (1f - cos((2.0 * PI * n / (analysisWindow - 1)).toFloat()))
                s0 = ordered[n] * window + coeff * s1 - s2
                s2 = s1
                s1 = s0
            }
            val power = (s1 * s1 + s2 * s2 - coeff * s1 * s2).coerceAtLeast(0f)
            val magnitude = sqrt(power) / (analysisWindow * 0.35f)
            // Slight perceptual treble lift so higher bins feel balanced
            val tilted = magnitude * (0.85f + bin * 0.04f)
            val clamped = tilted.coerceIn(0f, 1f)
            val prev = smoothSpectrum[bin]
            val smoothed = if (clamped > prev) prev * 0.35f + clamped * 0.65f else prev * 0.72f + clamped * 0.28f
            smoothSpectrum[bin] = smoothed
            spectrum[bin] = smoothed
            if (bin < 4) bassAccum += smoothed
        }

        val rawBass = (bassAccum / 4f).coerceIn(0f, 1f)
        // Also fold RMS energy so quiet sub-bass still pulses smoothly
        var rmsSum = 0f
        for (s in ordered) rmsSum += abs(s)
        val rms = (rmsSum / analysisWindow * 2.8f).coerceIn(0f, 1f)
        val combinedBass = (rawBass * 0.65f + rms * 0.35f).coerceIn(0f, 1f)
        smoothBass = if (combinedBass > smoothBass) {
            smoothBass * 0.3f + combinedBass * 0.7f
        } else {
            smoothBass * 0.78f + combinedBass * 0.22f
        }

        snapshotRef.set(
            AudioTelemetrySnapshot(
                spectrumLevels = spectrum,
                waveformSamples = waveform,
                bassEnergy = smoothBass,
                timestampMs = nowMs
            )
        )
    }

    override fun onReset() {
        sampleBuffer.fill(0f)
        sampleWriteIdx = 0
        resetTelemetry()
    }
}
