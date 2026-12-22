package app.otto.garage

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object WatchIntervals {
    val REFRESH_EVERY = 5.minutes
    val CODES_EVERY = 1.minutes
    val LIVE_EVERY = 10.seconds
    val SILENT_CAR_EVERY = 1.minutes
    val PULSE_EVERY = 5.seconds
    val AWAKE_FOR = 15.minutes
}
