package app.otto.voice.onnx

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal class RealFft400 {
    private val fft = StockhamFft(HALF, intArrayOf(4, 2, 5, 5))
    private val zr = FloatArray(HALF)
    private val zi = FloatArray(HALF)
    private val wr = FloatArray(HALF + 1) { cos(-2.0 * PI * it / SIZE).toFloat() }
    private val wi = FloatArray(HALF + 1) { sin(-2.0 * PI * it / SIZE).toFloat() }

    fun transform(x: FloatArray, outRe: FloatArray, outIm: FloatArray) {
        for (i in 0 until HALF) {
            zr[i] = x[2 * i]
            zi[i] = x[2 * i + 1]
        }
        fft.transform(zr, zi)
        for (k in 0..HALF) {
            val a = k % HALF
            val b = (HALF - k) % HALF
            val evenRe = 0.5f * (zr[a] + zr[b])
            val evenIm = 0.5f * (zi[a] - zi[b])
            val oddRe = 0.5f * (zi[a] + zi[b])
            val oddIm = -0.5f * (zr[a] - zr[b])
            outRe[k] = evenRe + wr[k] * oddRe - wi[k] * oddIm
            outIm[k] = evenIm + wr[k] * oddIm + wi[k] * oddRe
        }
    }

    private companion object {
        const val SIZE = 400
        const val HALF = SIZE / 2
    }
}
