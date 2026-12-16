package app.otto.ios

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_create
import platform.darwin.dispatch_queue_t

internal class BluetoothQueue {
    val queue: dispatch_queue_t = dispatch_queue_create("app.otto.bluetooth", null)

    fun post(block: () -> Unit) {
        dispatch_async(queue, block)
    }

    suspend fun <T> run(block: () -> T): T = suspendCancellableCoroutine { done ->
        dispatch_async(queue) { done.resumeWith(runCatching(block)) }
    }
}
