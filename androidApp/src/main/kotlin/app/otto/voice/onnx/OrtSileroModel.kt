package app.otto.voice.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import app.otto.voice.AudioWindow
import app.otto.voice.turn.SileroModel
import app.otto.voice.turn.SileroStep
import java.nio.FloatBuffer
import java.nio.LongBuffer

class OrtSileroModel(private val session: OrtSession) : SileroModel {
    override fun run(audio: FloatArray, state: FloatArray): SileroStep {
        val env = OrtEnvironment.getEnvironment()
        return OnnxTensor.createTensor(env, FloatBuffer.wrap(audio), SileroModel.AUDIO_SHAPE).use { input ->
            OnnxTensor.createTensor(env, FloatBuffer.wrap(state), SileroModel.STATE_SHAPE).use { memory ->
                OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(AudioWindow.SAMPLE_RATE_HZ.toLong())), longArrayOf()).use { rate ->
                    session.run(mapOf("input" to input, "state" to memory, "sr" to rate)).use { out ->
                        val next = FloatArray(SileroModel.STATE_SIZE).also { (out[1] as OnnxTensor).floatBuffer.get(it) }
                        SileroStep((out[0] as OnnxTensor).floatBuffer.get(), next)
                    }
                }
            }
        }
    }
}
