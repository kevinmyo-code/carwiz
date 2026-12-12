package app.otto.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

const val ODOMETER_ROUNDING_SLACK_MILES = 500
const val MOST_MILES_IN_A_DAY = 1_000

sealed interface OdometerCheck {
    data object Plausible : OdometerCheck

    data class FarBelowLast(val last: OdometerReading) : OdometerCheck

    data class TooFarAboveLast(val last: OdometerReading) : OdometerCheck
}

fun checkOdometer(miles: Miles, last: OdometerReading?, now: Instant): OdometerCheck {
    if (last == null) return OdometerCheck.Plausible
    val days = maxOf(1.0, (now - last.at) / 1.days)
    return when {
        miles.value < last.miles.value - ODOMETER_ROUNDING_SLACK_MILES -> OdometerCheck.FarBelowLast(last)
        miles.value - last.miles.value > days * MOST_MILES_IN_A_DAY -> OdometerCheck.TooFarAboveLast(last)
        else -> OdometerCheck.Plausible
    }
}
