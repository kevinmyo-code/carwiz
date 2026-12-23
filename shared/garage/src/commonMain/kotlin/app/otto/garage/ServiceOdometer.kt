package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.Miles
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.checkOdometer
import app.otto.model.isOld
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

internal fun SavedCar.odometerMovedBy(entry: ServiceEntry, now: Instant, zone: TimeZone): SavedCar {
    val miles = entry.mileage?.takeUnless(::isTheEstimate) ?: return this
    val reading = OdometerReading(miles, minOf(entry.done.span(zone).endInclusive, now), OdometerSource.Told)
    val estimatedSince = odometers.estimate?.let { it.at > reading.at && it.miles.value >= miles.value } ?: false
    return if (!estimatedSince && !reading.isOld(now) && reading.movesOn(odometers.lastRead)) readOdometer(reading) else this
}

internal fun SavedCar.odometerCorrectedBy(was: ServiceEntry, entry: ServiceEntry, now: Instant, zone: TimeZone): SavedCar {
    if (entry.mileage == was.mileage && entry.done == was.done) return this
    val miles = entry.mileage
    val cameFromEntry = odometers.told?.takeIf { it.miles == was.mileage && it.at in was.done.span(zone) }
    if (cameFromEntry == null || miles == null || miles == was.mileage) return odometerMovedBy(entry, now, zone)
    return if (checkOdometer(miles, last = null, now) == OdometerCheck.Plausible) readOdometer(cameFromEntry.copy(miles = miles)) else this
}

private const val ESTIMATE_MOVES_WHILE_TYPING_MILES = 15

private fun SavedCar.isTheEstimate(miles: Miles): Boolean =
    odometers.estimate?.let { miles.value in it.miles.value - ESTIMATE_MOVES_WHILE_TYPING_MILES..it.miles.value } ?: false

private fun OdometerReading.movesOn(last: OdometerReading?): Boolean =
    checkOdometer(miles, last, at) == OdometerCheck.Plausible && (last == null || (at > last.at && miles.value > last.miles.value))

internal fun DoneWhen.span(zone: TimeZone): ClosedRange<Instant> = when (this) {
    is DoneWhen.On -> day.atStartOfDayIn(zone)..day.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
    is DoneWhen.About -> roughly..roughly
}
