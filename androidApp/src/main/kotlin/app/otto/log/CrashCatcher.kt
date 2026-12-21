package app.otto.log

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

fun catchCrashes(keep: suspend (Throwable) -> Unit) {
    val before = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, crash ->
        try {
            runBlocking { withTimeoutOrNull(KEEP_TIME) { keep(crash) } }
        } finally {
            before?.uncaughtException(thread, crash)
        }
    }
}

private val KEEP_TIME = 2.seconds
