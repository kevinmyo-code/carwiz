package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark

internal class TimedSpeaker(private val speaker: Speaker, private val timer: TurnTimer) : Speaker by speaker {
    private var quietStarts: TimeMark? = null
    val quietFor: Duration get() = quietStarts?.elapsedNow()?.coerceAtLeast(Duration.ZERO) ?: Duration.INFINITE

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
        if (quietStarts?.hasNotPassedNow() == true) quietStarts = timer.stopwatch()
    }

    private fun quietOnceItEnds() {
        quietStarts = timer.stopwatch() + speaker.untilQuiet
    }
}
