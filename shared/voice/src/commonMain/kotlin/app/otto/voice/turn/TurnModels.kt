package app.otto.voice.turn

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async

class TurnModels(loader: TurnModelLoader, scope: CoroutineScope) {
    val smartTurn: Deferred<SmartTurnModel> = scope.async(Dispatchers.IO) { loader.smartTurn(SMART_TURN, SMART_TURN_THREADS) }

    private val sileroModel: Deferred<SileroModel> = scope.async(Dispatchers.IO) { loader.silero(SILERO, SILERO_THREADS) }

    val silero: Deferred<SileroModel> = scope.async {
        smartTurn.await()
        sileroModel.await()
    }

    val turnOne: Deferred<TurnOneModel> = scope.async(Dispatchers.IO) {
        silero.await()
        loader.turnOne(TURN_ONE, TURN_ONE_THREADS)
    }

    companion object {
        const val SILERO = "turn/silero_vad_v6_2.onnx"
        const val SMART_TURN = "turn/smart-turn-v3.2-cpu.onnx"
        const val TURN_ONE = "turn/turn-1-mini.step.int8dyn.onnx"
        const val SILERO_THREADS = 1
        const val SMART_TURN_THREADS = 4
        const val TURN_ONE_THREADS = 1
    }
}
