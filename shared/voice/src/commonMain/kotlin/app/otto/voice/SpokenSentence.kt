package app.otto.voice

import kotlin.time.TimeMark
import kotlinx.coroutines.delay

class SpokenSentence(chars: Int, private val starts: TimeMark, private var ends: TimeMark) {
    var chars = chars
        private set

    private var stopped: Stopped? = null
    val started: Boolean get() = stopped?.started ?: starts.hasPassedNow()
    val heard: Boolean get() = stopped?.heard ?: ends.hasPassedNow()

    fun counts(chars: Int) {
        this.chars = chars
    }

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
