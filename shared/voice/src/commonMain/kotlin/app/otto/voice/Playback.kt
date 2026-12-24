package app.otto.voice

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

object Playback {
    const val SPEED = 1.05f
    private const val SAMPLES_PLAYED_IN_A_SECOND = ReplyAudio.SAMPLE_RATE_HZ * SPEED.toDouble()

    fun lasts(samples: Int): Duration = (samples / SAMPLES_PLAYED_IN_A_SECOND).seconds

    fun samplesIn(time: Duration): Int = (time.toDouble(DurationUnit.SECONDS) * SAMPLES_PLAYED_IN_A_SECOND).roundToInt()
}
