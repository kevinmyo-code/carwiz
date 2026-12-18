package app.otto.voice.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import app.otto.voice.turn.SmartTurnModel
import java.nio.FloatBuffer

class OrtSmartTurnModel(private val session: OrtSession) : SmartTurnModel {
    override fun finished(features: FloatArray): Float =
        OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(features), SmartTurnModel.FEATURES_SHAPE).use { input ->
            session.run(mapOf("input_features" to input)).use { out -> (out[0] as OnnxTensor).floatBuffer.get() }
        }
}
