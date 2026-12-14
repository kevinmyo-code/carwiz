package app.otto.obd

import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark

internal class FrameCap(private val started: TimeMark) {
    private var timeouts = 0

    fun reached(): Boolean = timeouts >= TIMEOUTS_AT_MOST || started.elapsedNow() >= BUDGET

    fun count(reading: Reading<*>) {
        if (reading == Reading.NotRead.TimedOut) timeouts++
    }

    private companion object {
        val BUDGET = 8.seconds
        const val TIMEOUTS_AT_MOST = 2
    }
}
