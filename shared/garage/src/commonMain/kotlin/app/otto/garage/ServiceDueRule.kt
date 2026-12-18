package app.otto.garage

import app.otto.model.DAYS_IN_A_MONTH
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

fun serviceDue(log: MaintenanceLog, odometer: OdometerReading?, now: Instant): List<ServiceDue> = ServiceItem.entries.map { item ->
    log.entries.filter { it.item == item }.maxByOrNull { it.done.roughly }?.let { due(it, odometer, now) } ?: ServiceDue.NoHistory(item)
}

fun SavedCar.serviceDue(now: Instant): List<ServiceDue> = serviceDue(maintenance, odometers.current, now)

private fun due(newest: ServiceEntry, odometer: OdometerReading?, now: Instant): ServiceDue {
    val interval = ServiceIntervals.of(newest.item)
    val dueAt = newest.done.roughly + (interval.months * DAYS_IN_A_MONTH).days
    val daysLeft = (dueAt - now).inWholeDays.toInt()
    val milesLeft = milesSince(newest, odometer)?.let { interval.miles.value - it }
    return when {
        daysLeft < 0 || (milesLeft != null && milesLeft < 0) ->
            ServiceDue.Overdue(newest.item, milesLeft?.takeIf { it < 0 }?.let { Miles(-it) }, daysLeft.takeIf { it < 0 }?.let { -it })
        daysLeft <= ServiceIntervals.DUE_SOON_DAYS || (milesLeft != null && milesLeft <= ServiceIntervals.DUE_SOON_MILES.value) ->
            ServiceDue.DueSoon(newest.item, milesLeft?.let(::Miles), daysLeft)
        else -> ServiceDue.NotDue(newest.item, milesLeft?.let(::Miles), daysLeft)
    }
}

private fun milesSince(entry: ServiceEntry, odometer: OdometerReading?): Int? {
    val doneAt = entry.mileage ?: return null
    val reading = odometer ?: return null
    return (reading.miles.value - doneAt.value).takeIf { it >= 0 }
}
