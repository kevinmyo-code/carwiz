package app.otto.voice.onnx

import app.otto.voice.turn.SileroModel
import app.otto.voice.turn.SmartTurnModel
import app.otto.voice.turn.TurnModelLoader
import app.otto.voice.turn.TurnOneModel

class OrtTurnModels(private val bytes: (path: String) -> ByteArray) : TurnModelLoader {
    override fun silero(path: String, threads: Int): SileroModel = OrtSileroModel(onnxSession(bytes(path), threads))

    override fun smartTurn(path: String, threads: Int): SmartTurnModel = OrtSmartTurnModel(onnxSession(bytes(path), threads))

    override fun turnOne(path: String, threads: Int): TurnOneModel = OrtTurnOneModel(onnxSession(bytes(path), threads))
}
