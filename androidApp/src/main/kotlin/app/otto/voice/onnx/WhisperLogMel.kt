package app.otto.voice.onnx

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

internal class WhisperLogMel {
    private val window = FloatArray(N_FFT) { (0.5 - 0.5 * cos(2.0 * PI * it / N_FFT)).toFloat() }
    private val fft = RealFft400()
    private val mels = MelFilterBank(SAMPLE_RATE, N_BINS, N_MELS)
    private val windowRe = FloatArray(N_BINS)
    private val windowIm = FloatArray(N_BINS)
    private val frame = FloatArray(N_FFT)
    private val re = FloatArray(N_BINS)
    private val im = FloatArray(N_BINS)
    private val power = FloatArray(N_BINS)

    init {
        fft.transform(window, windowRe, windowIm)
    }

    fun extract(audio: FloatArray): FloatArray {
        val base = audio.size - N_SAMPLES
        val scale = Scale.of(audio, max(0, base))
        val out = FloatArray(N_MELS * N_FRAMES)
        var top = Float.NEGATIVE_INFINITY
        for (t in 0 until N_FRAMES) {
            spectrum(audio, base, t * HOP - N_FFT / 2)
            normalisedPower(scale)
            for (mel in 0 until N_MELS) {
                val value = log10(max(MEL_FLOOR, mels.energy(mel, power).toDouble())).toFloat()
                out[mel * N_FRAMES + t] = value
                top = max(top, value)
            }
        }
        val floor = top - DYNAMIC_RANGE
        for (i in out.indices) out[i] = (max(out[i], floor) + 4f) / 4f
        return out
    }

    private fun spectrum(audio: FloatArray, base: Int, start: Int) {
        if (start >= 0 && base + start + N_FFT <= 0) {
            re.fill(0f)
            im.fill(0f)
            return
        }
        for (i in 0 until N_FFT) frame[i] = reflected(audio, base, start + i) * window[i]
        fft.transform(frame, re, im)
    }

    private fun normalisedPower(scale: Scale) {
        for (k in 0 until N_BINS) {
            val r = re[k] - scale.mean * windowRe[k]
            val i = im[k] - scale.mean * windowIm[k]
            power[k] = (r * r + i * i) * scale.inverseVariance
        }
    }

    private fun reflected(audio: FloatArray, base: Int, at: Int): Float {
        val inWindow = when {
            at < 0 -> -at
            at >= N_SAMPLES -> 2 * (N_SAMPLES - 1) - at
            else -> at
        }
        val index = base + inWindow
        return if (index < 0 || index >= audio.size) 0f else audio[index]
    }

    private class Scale(val mean: Float, val inverseVariance: Float) {
        companion object {
            fun of(audio: FloatArray, first: Int): Scale {
                var sum = 0.0
                for (i in first until audio.size) sum += audio[i]
                val mean = sum / N_SAMPLES
                var squares = (N_SAMPLES - (audio.size - first)) * mean * mean
                for (i in first until audio.size) {
                    val d = audio[i] - mean
                    squares += d * d
                }
                val std = sqrt(squares / N_SAMPLES + VARIANCE_FLOOR)
                return Scale(mean.toFloat(), (1.0 / (std * std)).toFloat())
            }
        }
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val N_SAMPLES = 8 * SAMPLE_RATE
        const val N_FFT = 400
        const val HOP = 160
        const val N_BINS = N_FFT / 2 + 1
        const val N_MELS = 80
        const val N_FRAMES = 800
        private const val MEL_FLOOR = 1e-10
        private const val VARIANCE_FLOOR = 1e-7
        private const val DYNAMIC_RANGE = 8f
    }
}
