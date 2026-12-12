package app.otto.voice.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import app.otto.voice.AudioWindow
import app.otto.voice.VoiceActivity
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SileroVoiceActivity(private val session: Deferred<OrtSession>) : VoiceActivity {
    private val state = FloatArray(STATE_SIZE)
    private val input = FloatArray(CONTEXT + AudioWindow.SAMPLES)

    override suspend fun speechProbability(window: AudioWindow): Float {
        val model = session.await()
        return withContext(Dispatchers.Default) { score(model, window) }
    }

    private fun score(model: OrtSession, window: AudioWindow): Float {
        window.pcm.forEachIndexed { i, sample -> input[CONTEXT + i] = sample.toUnitFloat() }
        val env = OrtEnvironment.getEnvironment()
        return OnnxTensor.createTensor(env, FloatBuffer.wrap(input), INPUT_SHAPE).use { audio ->
            OnnxTensor.createTensor(env, FloatBuffer.wrap(state), STATE_SHAPE).use { memory ->
                OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(AudioWindow.SAMPLE_RATE_HZ.toLong())), longArrayOf()).use { rate ->
                    model.run(mapOf("input" to audio, "state" to memory, "sr" to rate)).use { out ->
                        (out[1] as OnnxTensor).floatBuffer.get(state)
                        input.copyInto(input, 0, AudioWindow.SAMPLES)
                        (out[0] as OnnxTensor).floatBuffer.get()
                    }
                }
            }
        }
    }

    private companion object {
        const val CONTEXT = 64
        const val STATE_SIZE = 2 * 128
        val INPUT_SHAPE = longArrayOf(1, (CONTEXT + AudioWindow.SAMPLES).toLong())
        val STATE_SHAPE = longArrayOf(2, 1, 128)
    }
}
