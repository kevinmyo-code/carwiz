package app.otto.garage

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object DriveLimits {
    const val HOT_FROM_CELSIUS = 115.0
    const val COOLED_BELOW_CELSIUS = 105.0
    const val LONG_TRIM_MOVE_POINTS = 10.0
    const val TRIM_TOTAL_BEYOND_PERCENT = 25.0
    val TRIM_TOTAL_FOR = 10.seconds
    val TRIM_AGAIN_AFTER = 10.minutes
    const val SILENCE_ALERTS_FROM_KMH = 40.0
    val SILENT_WITHIN_OF_SPEED = 30.seconds
    val SILENT_FOR = 20.seconds
    val ONE_LINE_EVERY = 2.minutes
    val PARKED_AFTER_SILENT_FOR = 5.minutes
    val ANOTHER_CAR_AFTER_AWAY_FOR = 1.minutes
}
