package app.otto.voice.turn

import app.otto.voice.AudioWindow
import app.otto.voice.TurnListener
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TurnOneListener(private val model: Deferred<TurnOneModel>) : TurnListener {
    private val pending = FloatArray(TurnOneModel.STEP_SAMPLES)
    private var pendingSamples = 0
    private var state = TurnOneState.atStart()
    private var over = 0f

    override suspend fun startTurn(): Boolean {
        if (!model.isCompleted) return false
        model.await()
        pendingSamples = 0
        state = TurnOneState.atStart()
        over = 0f
        return true
    }

    override suspend fun hear(window: AudioWindow) {
        for (sample in window.pcm) pending[pendingSamples++] = sample.toUnitFloat()
        if (pendingSamples < TurnOneModel.STEP_SAMPLES) return
        val step = step(pending)
        state = step.state
        over = step.over.last()
        pendingSamples = 0
    }

    override suspend fun overScore(): Float {
        if (pendingSamples == 0) return over
        val soFar = pending.copyOf().apply { fill(0f, fromIndex = pendingSamples) }
        return step(soFar).over[(pendingSamples / TurnOneModel.FRAME_SAMPLES - 1).coerceAtLeast(0)]
    }

    private suspend fun step(audio: FloatArray): TurnOneStep {
        val turnOne = model.await()
        return withContext(Dispatchers.Default) { turnOne.step(audio, state) }
    }
}
