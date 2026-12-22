package app.otto

import android.os.Looper
import org.robolectric.Shadows.shadowOf

fun runMainUntil(what: String, done: () -> Boolean) {
    repeat(500) {
        shadowOf(Looper.getMainLooper()).idle()
        if (done()) return
        Thread.sleep(10)
    }
    error("$what did not happen in 5 s")
}
