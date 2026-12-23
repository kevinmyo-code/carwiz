package app.otto.voice

import kotlin.time.TimeMark
import kotlinx.coroutines.delay

class SpokenSentence(val chars: Int, private val starts: TimeMark, private var ends: TimeMark) {
    private var stopped: Stopped? = null
    val started: Boolean get() = stopped?.started ?: starts.hasPassedNow()
    val heard: Boolean get() = stopped?.heard ?: ends.hasPassedNow()

    fun playsUntil(mark: TimeMark) {
        ends = mark
    }

    suspend fun heardOut(): Boolean {
        while (stopped == null && !heard) delay(-ends.elapsedNow())
        return heard
    }

    fun stop() {
        if (stopped == null) stopped = Stopped(started, heard)
    }

    private class Stopped(val started: Boolean, val heard: Boolean)
}
