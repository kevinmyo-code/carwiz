package app.otto.ios

import kotlin.experimental.ExperimentalNativeApi
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalNativeApi::class)
internal fun catchCrashes(keep: suspend (Throwable) -> Unit) {
    setUnhandledExceptionHook { crash ->
        try {
            runBlocking { withTimeoutOrNull(2.seconds) { keep(crash) } }
        } finally {
            terminateWithUnhandledException(crash)
        }
    }
}
