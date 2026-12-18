package app.otto.voice

import kotlinx.coroutines.CoroutineScope

class SpeculationSlot(private val answerer: Answerer) {
    private var held: Speculation? = null

    fun guess(scope: CoroutineScope, words: ModelMessage.UserSaid) {
        if (held?.guesses(words) == true) return
        held?.discard(SpeculationLoss.Changed)
        held = answerer.speculate(scope, words)
    }

    fun take(): Speculation? = held.also { held = null }

    fun drop(loss: SpeculationLoss = SpeculationLoss.Unused) {
        held?.discard(loss)
        held = null
    }
}
