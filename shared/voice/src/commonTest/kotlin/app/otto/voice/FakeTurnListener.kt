package app.otto.voice

import kotlinx.coroutines.delay

class FakeTurnListener(
    private val score: Float = 0.5f,
    private val takesMs: Long = 0,
    private val fails: Boolean = false,
    private val loaded: (turn: Int) -> Boolean = { true },
) : TurnListener {
    val turns = mutableListOf<MutableList<AudioWindow>>()
    var scored = 0
        private set
    private var asked = 0

    override suspend fun startTurn(): Boolean {
        asked++
        if (!loaded(asked)) return false
        turns += mutableListOf<AudioWindow>()
        return true
    }

    override suspend fun hear(window: AudioWindow) {
        turns.last() += window
    }

    override suspend fun overScore(): Float {
        scored++
        delay(takesMs)
        check(!fails) { "listener failed" }
        return score
    }
}
