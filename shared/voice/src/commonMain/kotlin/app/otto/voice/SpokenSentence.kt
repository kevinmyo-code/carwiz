package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.delay

class SpokenSentence(val chars: Int, private val starts: TimeMark, private var ends: TimeMark) {
    private var stopped: Stopped? = null
    val started: Boolean get() = playedFor >= Duration.ZERO
    val heard: Boolean get() = stopped?.heard ?: ends.hasPassedNow()
    val takenIn: Boolean get() = heard || playedFor >= TIME_TO_REACT
    private val playedFor: Duration get() = stopped?.playedFor ?: starts.elapsedNow()

    fun playsUntil(mark: TimeMark) {
        ends = mark
    }

    suspend fun heardOut(): Boolean {
        while (stopped == null && !heard) delay(-ends.elapsedNow())
        return heard
    }

    fun stop() {
        if (stopped == null) stopped = Stopped(playedFor, heard)
    }

    private class Stopped(val playedFor: Duration, val heard: Boolean)

    companion object {
        val TIME_TO_REACT = 600.milliseconds
    }
}
