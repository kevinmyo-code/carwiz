package app.otto.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

const val ODOMETER_ROUNDING_SLACK_MILES = 500
const val MOST_MILES_IN_A_DAY = 1_000
const val MOST_MILES_ON_A_FIRST_READING = 1_000_000

sealed interface OdometerCheck {
    data object Plausible : OdometerCheck

    data object FirstReadingTooHigh : OdometerCheck

    data class FarBelowLast(val last: OdometerReading) : OdometerCheck

    data class TooFarAboveLast(val last: OdometerReading) : OdometerCheck
}

fun checkOdometer(miles: Miles, last: OdometerReading?, now: Instant): OdometerCheck {
    if (last == null) return if (miles.value > MOST_MILES_ON_A_FIRST_READING) OdometerCheck.FirstReadingTooHigh else OdometerCheck.Plausible
    return when {
        miles.value < last.miles.value - ODOMETER_ROUNDING_SLACK_MILES -> OdometerCheck.FarBelowLast(last)
        miles.value - last.miles.value > mostMilesBetween(last.at, now) -> OdometerCheck.TooFarAboveLast(last)
        else -> OdometerCheck.Plausible
    }
}

internal fun mostMilesBetween(start: Instant, end: Instant): Double = maxOf(1.0, (end - start) / 1.days) * MOST_MILES_IN_A_DAY
