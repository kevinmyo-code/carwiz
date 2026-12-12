package app.otto.voice.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import app.otto.voice.AudioWindow
import app.otto.voice.TurnEndModel
import java.nio.FloatBuffer
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmartTurnEnd(private val session: Deferred<OrtSession>) : TurnEndModel {
    private val inference = Dispatchers.Default.limitedParallelism(1)
    private val features = WhisperLogMel()

    override suspend fun finishedScore(turn: List<AudioWindow>): Float {
        val model = session.await()
        return withContext(inference) { score(model, features.extract(lastSeconds(turn))) }
    }

    private fun score(model: OrtSession, features: FloatArray): Float =
        OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(features), INPUT_SHAPE).use { input ->
            model.run(mapOf("input_features" to input)).use { out -> (out[0] as OnnxTensor).floatBuffer.get() }
        }

    private fun lastSeconds(turn: List<AudioWindow>): FloatArray {
        val total = turn.sumOf { it.pcm.size }
        val audio = FloatArray(minOf(total, WhisperLogMel.N_SAMPLES))
        var skip = total - audio.size
        var at = 0
        for (window in turn) {
            for (sample in window.pcm) {
                if (skip > 0) skip-- else audio[at++] = sample.toUnitFloat()
            }
        }
        return audio
    }

    private companion object {
        val INPUT_SHAPE = longArrayOf(1, WhisperLogMel.N_MELS.toLong(), WhisperLogMel.N_FRAMES.toLong())
    }
}
