package app.otto.ios

import app.otto.voice.AudioWindow
import app.otto.voice.turn.SileroModel
import app.otto.voice.turn.SileroStep
import app.otto.voice.turn.SmartTurnModel
import app.otto.voice.turn.TurnModelLoader
import platform.Foundation.NSBundle

internal class NativeTurnModels(private val onnx: OnnxModels) : TurnModelLoader {
    override fun silero(path: String, threads: Int): SileroModel = NativeSileroModel(onnx.load(inBundle(path), threads))

    override fun smartTurn(path: String, threads: Int): SmartTurnModel = NativeSmartTurnModel(onnx.load(inBundle(path), threads))

    private fun inBundle(path: String): String = "${checkNotNull(NSBundle.mainBundle.resourcePath) { "the app bundle has no resource folder" }}/$path"
}

private class NativeSileroModel(private val model: OnnxModel) : SileroModel {
    override fun run(audio: FloatArray, state: FloatArray): SileroStep {
        val out = model.run(
            listOf(
                OnnxInput("input", audio.toNsData(), SileroModel.AUDIO_SHAPE.toList(), OnnxElement.Float32),
                OnnxInput("state", state.toNsData(), SileroModel.STATE_SHAPE.toList(), OnnxElement.Float32),
                OnnxInput("sr", longArrayOf(AudioWindow.SAMPLE_RATE_HZ.toLong()).toNsData(), emptyList(), OnnxElement.Int64),
            ),
        )
        return SileroStep(out[0].toFloatArray()[0], out[1].toFloatArray())
    }
}

private class NativeSmartTurnModel(private val model: OnnxModel) : SmartTurnModel {
    override fun finished(features: FloatArray): Float =
        model.run(listOf(OnnxInput("input_features", features.toNsData(), SmartTurnModel.FEATURES_SHAPE.toList(), OnnxElement.Float32)))[0].toFloatArray()[0]
}
