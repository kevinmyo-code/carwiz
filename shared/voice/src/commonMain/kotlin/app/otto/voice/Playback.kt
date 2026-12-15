package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

object Playback {
    const val SPEED = 1.05f

    fun lasts(samples: Int): Duration = (samples / (ReplyAudio.SAMPLE_RATE_HZ * SPEED.toDouble())).seconds
}
