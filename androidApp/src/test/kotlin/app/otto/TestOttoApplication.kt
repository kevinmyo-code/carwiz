package app.otto

import ai.onnxruntime.OrtSession

class TestOttoApplication : OttoApplication() {
    override fun openTurnModel(path: String, threads: Int): OrtSession = error("Robolectric tests run without the native turn model $path")
}
