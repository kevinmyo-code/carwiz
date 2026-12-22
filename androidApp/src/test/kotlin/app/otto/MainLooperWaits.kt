package app.otto

import android.os.Looper
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import org.robolectric.Shadows.shadowOf

private val LIMIT = 30.seconds

fun runMainUntil(what: String, done: () -> Boolean) {
    val began = TimeSource.Monotonic.markNow()
    while (true) {
        shadowOf(Looper.getMainLooper()).idle()
        if (done()) return
        check(began.elapsedNow() < LIMIT) { "$what did not happen in $LIMIT" }
        Thread.sleep(10)
    }
}
