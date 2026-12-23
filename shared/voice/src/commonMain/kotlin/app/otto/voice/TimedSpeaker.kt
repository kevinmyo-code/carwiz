package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark

internal class TimedSpeaker(private val speaker: Speaker, private val timer: TurnTimer) : Speaker by speaker {
    private var quietFrom: TimeMark? = null
    val quietFor: Duration get() = quietFrom?.elapsedNow()?.coerceAtLeast(Duration.ZERO) ?: Duration.INFINITE

    override fun play(clip: Clip) {
        speaker.play(clip)
        quietOnceItEnds()
    }

    override fun play(audio: ReplyAudio) {
        speaker.play(audio)
        quietOnceItEnds()
    }

    override fun stop() {
        speaker.stop()
        if (quietFor == Duration.ZERO) quietFrom = timer.stopwatch()
    }

    private fun quietOnceItEnds() {
        quietFrom = timer.stopwatch() + speaker.untilQuiet
    }
}
