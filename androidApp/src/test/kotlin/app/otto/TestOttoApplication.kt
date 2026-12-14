package app.otto

import ai.onnxruntime.OrtSession
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class TestOttoApplication : OttoApplication() {
    override val pastCallsWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override fun openTurnModel(path: String, threads: Int): OrtSession = error("Robolectric tests run without the native turn model $path")
}
