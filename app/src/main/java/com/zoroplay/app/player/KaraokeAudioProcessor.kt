package com.zoroplay.app.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Shared handle so the UI/ViewModel can adjust live vocal reduction smoothly
 * without rebuilding ExoPlayer.
 */
@UnstableApi
object KaraokeAudioProcessorHolder {
    val processor: KaraokeAudioProcessor = KaraokeAudioProcessor()
}

/**
 * Real-time bass-preserving mid-side vocal suppressor.
 *
 * Most studio stereo mixes pan lead vocals dead center (Mid channel above ~160 Hz),
 * while kick/bass live below ~160 Hz and guitars/synths/reverb spread to the Side channel.
 * Attenuating only the Mid high-pass band reduces lead vocals while keeping the beat punchy.
 */
@UnstableApi
class KaraokeAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var reductionAmount: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
        }

    private var midLowState: Float = 0f
    private var lowPassAlpha: Float = 0.02f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        // Only process 16-bit PCM stereo; safely pass through everything else.
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8_000).toFloat()
        val cutoffHz = 185f
        lowPassAlpha = (1f - exp((-2.0 * Math.PI * cutoffHz) / sr)).toFloat().coerceIn(0.001f, 0.5f)
        midLowState = 0f
        return inputAudioFormat
    }

    override fun onFlush() {
        midLowState = 0f
    }

    override fun onReset() {
        midLowState = 0f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val amount = reductionAmount

        // Fast bypass when vocal reduction is off.
        if (amount <= 0.005f) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val alpha = lowPassAlpha
        val atten = 1f - amount * 0.96f
        val gain = 1f + amount * 0.35f
        var lp = midLowState

        while (inputBuffer.remaining() >= 4) {
            val left = inputBuffer.short.toFloat()
            val right = inputBuffer.short.toFloat()

            val mid = 0.5f * (left + right)
            val side = 0.5f * (left - right)

            // 1-pole low-pass keeps kick & bass guitar centered and intact.
            lp += alpha * (mid - lp)
            val vocalBand = mid - lp
            val processedMid = lp + vocalBand * atten

            val outL = ((processedMid + side) * gain).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            val outR = ((processedMid - side) * gain).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

            outputBuffer.putShort(outL)
            outputBuffer.putShort(outR)
        }

        // Copy any trailing byte safely if present.
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }

        midLowState = lp
        outputBuffer.flip()
    }
}
