package app.otto.voice.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import app.otto.voice.turn.TurnOneModel
import app.otto.voice.turn.TurnOneState
import app.otto.voice.turn.TurnOneStep
import java.nio.FloatBuffer

class OrtTurnOneModel(private val session: OrtSession) : TurnOneModel {
    override fun step(audio: FloatArray, state: List<FloatArray>): TurnOneStep {
        val inputs = mutableMapOf<String, OnnxTensor>()
        return try {
            inputs[TurnOneModel.AUDIO] = tensor(audio, TurnOneModel.AUDIO_SHAPE)
            for (part in TurnOneState.entries) inputs[part.input] = tensor(state[part.ordinal], part.shape)
            session.run(inputs).use { out ->
                val values = out.map { (_, value) -> floats(value as OnnxTensor) }
                TurnOneStep(values.first(), values.drop(1))
            }
        } finally {
            inputs.values.forEach(OnnxTensor::close)
        }
    }

    private fun tensor(values: FloatArray, shape: LongArray) = OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(values), shape)

    private fun floats(tensor: OnnxTensor) = tensor.floatBuffer.let { buffer -> FloatArray(buffer.remaining()).also(buffer::get) }
}
