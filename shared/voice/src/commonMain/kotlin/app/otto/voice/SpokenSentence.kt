package app.otto.voice

import kotlin.time.TimeMark

class SpokenSentence(val chars: Int, private val starts: TimeMark, private var ends: TimeMark) {
    private var stopped: Stopped? = null
    val started: Boolean get() = stopped?.started ?: starts.hasPassedNow()
    val heard: Boolean get() = stopped?.heard ?: ends.hasPassedNow()

    fun playsUntil(mark: TimeMark) {
        ends = mark
    }

    fun stop() {
        if (stopped == null) stopped = Stopped(started, heard)
    }

    private class Stopped(val started: Boolean, val heard: Boolean)
}
