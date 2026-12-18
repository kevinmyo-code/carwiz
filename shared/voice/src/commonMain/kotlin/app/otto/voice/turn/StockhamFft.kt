package app.otto.voice.turn

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal class StockhamFft(private val n: Int, private val radices: IntArray) {
    private val cosT = FloatArray(n) { cos(-2.0 * PI * it / n).toFloat() }
    private val sinT = FloatArray(n) { sin(-2.0 * PI * it / n).toFloat() }
    private val yr = FloatArray(n)
    private val yi = FloatArray(n)
    private val ar = FloatArray(radices.max())
    private val ai = FloatArray(radices.max())

    init {
        require(radices.fold(1) { a, b -> a * b } == n) { "radices must multiply to $n" }
    }

    fun transform(re: FloatArray, im: FloatArray) {
        var xr = re
        var xi = im
        var tr = yr
        var ti = yi
        var len = n
        var stride = 1
        for (r in radices) {
            pass(r, len / r, stride, xr, xi, tr, ti)
            xr = tr.also { tr = xr }
            xi = ti.also { ti = xi }
            len /= r
            stride *= r
        }
        if (xr !== re) {
            xr.copyInto(re)
            xi.copyInto(im)
        }
    }

    private fun pass(r: Int, m: Int, stride: Int, xr: FloatArray, xi: FloatArray, tr: FloatArray, ti: FloatArray) {
        val twiddleStep = n / (m * r)
        val rootStep = n / r
        for (p in 0 until m) {
            for (q in 0 until stride) {
                for (j in 0 until r) {
                    ar[j] = xr[q + stride * (p + j * m)]
                    ai[j] = xi[q + stride * (p + j * m)]
                }
                for (k in 0 until r) {
                    var sr = 0f
                    var si = 0f
                    var idx = 0
                    for (j in 0 until r) {
                        sr += ar[j] * cosT[idx] - ai[j] * sinT[idx]
                        si += ar[j] * sinT[idx] + ai[j] * cosT[idx]
                        idx = (idx + k * rootStep) % n
                    }
                    val tw = (k * p * twiddleStep) % n
                    val o = q + stride * (r * p + k)
                    tr[o] = sr * cosT[tw] - si * sinT[tw]
                    ti[o] = sr * sinT[tw] + si * cosT[tw]
                }
            }
        }
    }
}
