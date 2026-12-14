package app.otto.garage

import app.otto.model.ASK_AGAIN_AFTER_NOT_KNOWN
import app.otto.model.CarId
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.newestFirst
import app.otto.model.stillNotKnown
import kotlin.time.Instant

data class MaintenanceLog(
    val entries: List<ServiceEntry> = emptyList(),
    val notKnown: Map<ServiceItem, Instant> = emptyMap(),
    val offeredAt: Instant? = null,
) {
    fun logged(entry: ServiceEntry): MaintenanceLog = copy(entries = entries + entry, notKnown = notKnown - entry.item)

    fun notKnown(item: ServiceItem, at: Instant): MaintenanceLog = copy(notKnown = notKnown + (item to at))

    fun newestFirst(): List<ServiceEntry> = entries.newestFirst()

    fun offered(at: Instant): MaintenanceLog = copy(offeredAt = at)

    fun offerDue(now: Instant): Boolean = offeredAt?.let { now - it > ASK_AGAIN_AFTER_NOT_KNOWN } ?: true

    fun quickCheck(now: Instant): List<ServiceItem> =
        ServiceItem.entries.filter { item -> entries.none { it.item == item } && !notKnown.stillNotKnown(item, now) }
}

fun Garage.logService(id: CarId, entry: ServiceEntry): Garage = changeLog(id) { it.logged(entry) }

fun Garage.serviceNotKnown(id: CarId, item: ServiceItem, at: Instant): Garage = changeLog(id) { it.notKnown(item, at) }

fun Garage.quickCheckOffered(id: CarId, at: Instant): Garage = changeLog(id) { it.offered(at) }

private fun Garage.changeLog(id: CarId, edit: (MaintenanceLog) -> MaintenanceLog): Garage =
    copy(cars = cars.map { if (it.id == id) it.copy(maintenance = edit(it.maintenance)) else it })
