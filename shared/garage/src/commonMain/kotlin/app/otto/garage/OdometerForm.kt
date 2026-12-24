package app.otto.garage

import app.otto.model.Miles
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.Units
import app.otto.model.checkOdometer
import kotlin.time.Instant

sealed interface OdometerFormRead {
    data object Empty : OdometerFormRead

    data object Wrong : OdometerFormRead

    data class Ready(val miles: Miles, val check: OdometerCheck) : OdometerFormRead
}

fun mileageTooHigh(typed: String, last: OdometerReading?, units: Units, now: Instant): Boolean =
    (readOdometerForm(typed, last, units, now) as? OdometerFormRead.Ready)?.check is OdometerCheck.TooFarAboveLast

fun readOdometerForm(typed: String, last: OdometerReading?, units: Units, now: Instant): OdometerFormRead {
    if (typed.isBlank()) return OdometerFormRead.Empty
    val miles = typedDistance(typed)?.let(units.distance::toMiles) ?: return OdometerFormRead.Wrong
    if (checkOdometer(miles, last = null, now) == OdometerCheck.FirstReadingTooHigh) return OdometerFormRead.Wrong
    return OdometerFormRead.Ready(miles, checkOdometer(miles, last, now))
}
