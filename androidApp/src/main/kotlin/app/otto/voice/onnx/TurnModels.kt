package app.otto.voice.onnx

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async

class TurnModels<S>(open: (path: String, threads: Int) -> S, scope: CoroutineScope) {
    val smartTurn: Deferred<S> = scope.async(Dispatchers.IO) { open(SMART_TURN, SMART_TURN_THREADS) }

    private val sileroSession: Deferred<S> = scope.async(Dispatchers.IO) { open(SILERO, SILERO_THREADS) }

    val silero: Deferred<S> = scope.async {
        smartTurn.await()
        sileroSession.await()
    }

    companion object {
        const val SILERO = "turn/silero_vad_v6_2.onnx"
        const val SMART_TURN = "turn/smart-turn-v3.2-cpu.onnx"
        const val SILERO_THREADS = 1
        const val SMART_TURN_THREADS = 4
    }
}
