package app.otto.garage

import app.otto.model.DAYS_IN_A_MONTH
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

fun serviceDue(log: MaintenanceLog, odometer: OdometerReading?, now: Instant): List<ServiceDue> = ServiceItem.entries.map { item ->
    log.entries.filter { it.listedItem == item }.maxByOrNull { it.done.roughly }?.let { due(item, log.interval(item), it, odometer, now) } ?: ServiceDue.NoHistory(item)
}

fun SavedCar.serviceDue(now: Instant): List<ServiceDue> = serviceDue(maintenance, odometers.current, now)

val ServiceDue.needsWork: Boolean get() = this is ServiceDue.Overdue || this is ServiceDue.DueSoon

private fun due(item: ServiceItem, interval: ServiceInterval, newest: ServiceEntry, odometer: OdometerReading?, now: Instant): ServiceDue {
    val daysLeft = interval.months?.let { months -> (newest.done.roughly + (months * DAYS_IN_A_MONTH).days - now).inWholeDays.toInt() }
    val milesLeft = interval.miles?.let { miles -> milesSince(newest, odometer)?.let { miles.value - it } }
    return when {
        daysLeft == null && milesLeft == null -> ServiceDue.MilesNotKnown(item)
        daysLeft.isBelow(0) || milesLeft.isBelow(0) ->
            ServiceDue.Overdue(item, milesLeft?.takeIf { it < 0 }?.let { Miles(-it) }, daysLeft?.takeIf { it < 0 }?.let { -it })
        daysLeft.isAtMost(ServiceIntervals.DUE_SOON_DAYS) || milesLeft.isAtMost(ServiceIntervals.DUE_SOON_MILES.value) ->
            ServiceDue.DueSoon(item, milesLeft?.let(::Miles), daysLeft)
        else -> ServiceDue.NotDue(item, milesLeft?.let(::Miles), daysLeft)
    }
}

private fun Int?.isBelow(limit: Int): Boolean = this != null && this < limit

private fun Int?.isAtMost(limit: Int): Boolean = this != null && this <= limit

private fun milesSince(entry: ServiceEntry, odometer: OdometerReading?): Int? {
    val doneAt = entry.mileage ?: return null
    val reading = odometer ?: return null
    return (reading.miles.value - doneAt.value).takeIf { it >= 0 }
}
