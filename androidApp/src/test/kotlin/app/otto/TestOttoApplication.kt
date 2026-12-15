package app.otto

import ai.onnxruntime.OrtSession
import app.otto.gemini.GeminiRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

open class TestOttoApplication : OttoApplication() {
    override val geminiRoute: GeminiRoute? get() = null

    override val pastCallsWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override val memoryWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override fun openTurnModel(path: String, threads: Int): OrtSession = error("Robolectric tests run without the native turn model $path")
}
