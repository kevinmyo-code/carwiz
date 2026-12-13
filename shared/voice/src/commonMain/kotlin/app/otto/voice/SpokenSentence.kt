package app.otto.voice

import kotlin.time.TimeMark

class SpokenSentence(val chars: Int, private val starts: TimeMark, private var ends: TimeMark) {
    val started: Boolean get() = starts.hasPassedNow()
    val heard: Boolean get() = ends.hasPassedNow()

    fun playsUntil(mark: TimeMark) {
        ends = mark
    }
}
