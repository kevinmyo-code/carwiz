package app.otto.voice

import kotlinx.coroutines.delay

class FakeTurnEndModel(private val takesMs: Long = 100, private val score: Float = 0.97f, private val fails: Boolean = false) : TurnEndModel {
    var checks = 0
        private set
    var lastTurn: List<AudioWindow> = emptyList()
        private set

    override suspend fun finishedScore(turn: List<AudioWindow>): Float {
        checks++
        lastTurn = turn
        delay(takesMs)
        check(!fails) { "smart turn failed" }
        return score
    }
}
