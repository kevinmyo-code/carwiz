package app.otto.voice

import kotlin.math.roundToInt

class MicWindows(fromHz: Int) {
    private val step = fromHz.toDouble() / AudioWindow.SAMPLE_RATE_HZ
    private var phase = 0.0
    private var sum = 0f
    private var count = 0
    private var level = 0f
    private val window = ShortArray(AudioWindow.SAMPLES)
    private var filled = 0

    init {
        require(fromHz > 0) { "the mic rate must be above zero, got $fromHz" }
    }

    fun feed(samples: FloatArray): List<AudioWindow> {
        val out = mutableListOf<AudioWindow>()
        for (sample in samples) {
            sum += sample
            count += 1
            phase += 1.0
            while (phase >= step) {
                phase -= step
                if (count > 0) level = sum / count
                sum = 0f
                count = 0
                window[filled++] = pcm(level)
                if (filled == window.size) {
                    out += AudioWindow(window.copyOf())
                    filled = 0
                }
            }
        }
        return out
    }

    private fun pcm(level: Float): Short = (level.coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt().toShort()
}
