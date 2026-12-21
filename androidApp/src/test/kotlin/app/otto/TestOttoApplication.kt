package app.otto

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

open class TestOttoApplication : OttoApplication() {
    override val backendUrl: String? get() = null

    override val pastCallsWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override val memoryWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override fun turnModelBytes(path: String): ByteArray = error("Robolectric tests run without the native turn model $path")
}
