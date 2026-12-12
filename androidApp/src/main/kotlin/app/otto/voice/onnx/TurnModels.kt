package app.otto.voice.onnx

import ai.onnxruntime.OrtSession
import android.content.res.AssetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async

class TurnModels(assets: AssetManager, scope: CoroutineScope) {
    val silero: Deferred<OrtSession> = scope.async(Dispatchers.IO) { onnxSession(assets.read(SILERO), SILERO_THREADS) }
    val smartTurn: Deferred<OrtSession> = scope.async(Dispatchers.IO) { onnxSession(assets.read(SMART_TURN), SMART_TURN_THREADS) }

    private fun AssetManager.read(path: String): ByteArray = open(path).use { it.readBytes() }

    companion object {
        const val SILERO = "turn/silero_vad_v6_2.onnx"
        const val SMART_TURN = "turn/smart-turn-v3.2-cpu.onnx"
        const val SILERO_THREADS = 1
        const val SMART_TURN_THREADS = 4
    }
}
