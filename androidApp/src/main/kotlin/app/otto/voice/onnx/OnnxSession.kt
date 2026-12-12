package app.otto.voice.onnx

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

fun onnxSession(model: ByteArray, threads: Int): OrtSession = OrtSession.SessionOptions().use { options ->
    options.setIntraOpNumThreads(threads)
    options.setInterOpNumThreads(1)
    options.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
    options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
    OrtEnvironment.getEnvironment().createSession(model, options)
}
