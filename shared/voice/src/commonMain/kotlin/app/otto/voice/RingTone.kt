package app.otto.voice

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal object RingTone {
    const val LENGTH_MS = 1_600
    private const val LOW_HZ = 440
    private const val HIGH_HZ = 480
    private const val FADE_MS = 15
    private const val PEAK = 6_000
    private val SAMPLES = (ReplyAudio.SAMPLE_RATE_HZ * LENGTH_MS * Playback.SPEED / 1_000).roundToInt()
    private const val FADE_SAMPLES = ReplyAudio.SAMPLE_RATE_HZ * FADE_MS / 1_000

    val audio: ReplyAudio = ReplyAudio(ShortArray(SAMPLES, ::sample))

    private fun sample(i: Int): Short {
        val seconds = i.toDouble() / ReplyAudio.SAMPLE_RATE_HZ
        val tones = sin(2 * PI * LOW_HZ * seconds) + sin(2 * PI * HIGH_HZ * seconds)
        return (tones / 2 * PEAK * fade(i)).toInt().toShort()
    }

    private fun fade(i: Int): Double = min(1.0, min(i, SAMPLES - 1 - i).toDouble() / FADE_SAMPLES)
}
