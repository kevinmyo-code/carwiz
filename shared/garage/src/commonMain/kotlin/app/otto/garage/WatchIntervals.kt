package app.otto.garage

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object WatchIntervals {
    val REFRESH_EVERY = 5.minutes
    val CODES_EVERY = 1.minutes
    val LIMITS_EVERY = 10.seconds
    val SILENT_CAR_EVERY = 1.minutes
}
