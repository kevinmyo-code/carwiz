package app.otto.garage

import app.otto.model.CarId
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.newestFirst
import app.otto.model.stillNotKnown
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

data class MaintenanceLog(
    val entries: List<ServiceEntry> = emptyList(),
    val notKnown: Map<ServiceItem, Instant> = emptyMap(),
    val offeredAt: Instant? = null,
    val intervals: Map<ServiceItem, ServiceInterval> = emptyMap(),
) {
    fun logged(entry: ServiceEntry): MaintenanceLog = copy(entries = entries + entry).underOwnRules()

    fun replaced(at: Int, entry: ServiceEntry): MaintenanceLog = copy(entries = entries.toMutableList().apply { set(at, entry) }).underOwnRules()

    fun removed(at: Int): MaintenanceLog = copy(entries = entries.toMutableList().apply { removeAt(at) })

    internal fun placeOf(entry: ServiceEntry): Int? = entries.indexOfFirst { it.savesAs(entry) }.takeIf { it >= 0 }

    fun entryNamed(name: EntryName): ServiceEntry? = entries.firstOrNull { it.entryName == name }

    fun notKnown(item: ServiceItem, at: Instant): MaintenanceLog = copy(notKnown = notKnown + (item to at)).underOwnRules()

    internal fun underOwnRules(): MaintenanceLog = copy(notKnown = notKnown - entries.mapNotNull { it.listedItem }.toSet())

    fun newestFirst(): List<ServiceEntry> = entries.newestFirst()

    fun offered(at: Instant): MaintenanceLog = copy(offeredAt = at)

    fun offerDue(): Boolean = offeredAt == null

    fun interval(item: ServiceItem): ServiceInterval = intervals[item] ?: ServiceIntervals.of(item)

    fun withIntervals(set: Map<ServiceItem, ServiceInterval>): MaintenanceLog =
        copy(intervals = intervals + set.filter { (item, interval) -> item in intervals || interval != ServiceIntervals.of(item) })

    fun quickCheck(now: Instant): List<ServiceItem> =
        ServiceItem.entries.filter { item -> entries.none { it.listedItem == item } && !notKnown.stillNotKnown(item, now) }
}

fun Garage.logService(id: CarId, entry: ServiceEntry, now: Instant, zone: TimeZone): Garage =
    changeCar(id) { it.copy(maintenance = it.maintenance.logged(entry)).odometerMovedBy(entry, now, zone) }

fun Garage.editService(id: CarId, was: ServiceEntry, entry: ServiceEntry, now: Instant, zone: TimeZone): Garage = changeCar(id) { car ->
    val place = car.maintenance.placeOf(was)
    when {
        place != null -> car.copy(maintenance = car.maintenance.replaced(place, entry)).entryEdited(was, entry, now, zone).odometerCorrectedBy(was, entry, now, zone)
        entry.savesAs(was) || car.maintenance.placeOf(entry) != null -> car
        else -> car.copy(maintenance = car.maintenance.logged(entry)).odometerCorrectedBy(was, entry, now, zone)
    }
}

fun Garage.deleteService(id: CarId, was: ServiceEntry, now: Instant, zone: TimeZone): Garage = changeEntry(id, was) { car, place ->
    val log = car.maintenance.removed(place)
    car.copy(maintenance = log).run { if (log.entries.any(was::savesAs)) this else entryDeleted(was).odometerUndoneBy(was, now, zone) }
}

fun Garage.serviceNotKnown(id: CarId, item: ServiceItem, at: Instant): Garage = changeLog(id) { it.notKnown(item, at) }

fun Garage.setIntervals(id: CarId, intervals: Map<ServiceItem, ServiceInterval>): Garage = changeLog(id) { it.withIntervals(intervals) }

fun Garage.quickCheckOffered(id: CarId, at: Instant): Garage = changeLog(id) { it.offered(at) }

private fun Garage.changeLog(id: CarId, edit: (MaintenanceLog) -> MaintenanceLog): Garage = changeCar(id) { it.copy(maintenance = edit(it.maintenance)) }

private fun Garage.changeEntry(id: CarId, was: ServiceEntry, edit: (SavedCar, Int) -> SavedCar): Garage =
    changeCar(id) { car -> car.maintenance.placeOf(was)?.let { edit(car, it) } ?: car }

internal fun Garage.changeCar(id: CarId, edit: (SavedCar) -> SavedCar): Garage = copy(cars = cars.map { if (it.id == id) it.requeueing(edit) else it })
