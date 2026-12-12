package app.otto.voice.onnx

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

internal class MelFilterBank(sampleRate: Int, bins: Int, mels: Int) {
    private val firstBin = IntArray(mels)
    private val weights: Array<FloatArray>

    init {
        val top = hzToMel(sampleRate / 2.0)
        val edges = DoubleArray(mels + 2) { melToHz(top * it / (mels + 1)) }
        val binHz = DoubleArray(bins) { sampleRate / 2.0 * it / (bins - 1) }
        weights = Array(mels) { mel ->
            val lower = edges[mel]
            val centre = edges[mel + 1]
            val upper = edges[mel + 2]
            val norm = 2.0 / (upper - lower)
            val full = DoubleArray(bins) { k -> max(0.0, min((binHz[k] - lower) / (centre - lower), (upper - binHz[k]) / (upper - centre))) * norm }
            val first = full.indexOfFirst { it > 0.0 }.coerceAtLeast(0)
            val last = full.indexOfLast { it > 0.0 }.coerceAtLeast(first)
            firstBin[mel] = first
            FloatArray(last - first + 1) { full[first + it].toFloat() }
        }
    }

    fun energy(mel: Int, power: FloatArray): Float {
        val w = weights[mel]
        val first = firstBin[mel]
        var sum = 0f
        for (i in w.indices) sum += w[i] * power[first + i]
        return sum
    }

    private companion object {
        const val LOG_START_HZ = 1_000.0
        const val LOG_START_MEL = 15.0
        val LOG_STEP = ln(6.4) / 27.0

        fun hzToMel(hz: Double): Double = if (hz >= LOG_START_HZ) LOG_START_MEL + ln(hz / LOG_START_HZ) / LOG_STEP else 3.0 * hz / 200.0

        fun melToHz(mel: Double): Double = if (mel >= LOG_START_MEL) LOG_START_HZ * exp(LOG_STEP * (mel - LOG_START_MEL)) else 200.0 * mel / 3.0
    }
}
