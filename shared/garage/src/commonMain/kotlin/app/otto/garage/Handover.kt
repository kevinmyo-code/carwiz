package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import kotlin.time.Instant

@ConsistentCopyVisibility
data class Handover internal constructor(val from: CarId, val to: CarId, internal val at: Instant, internal val visits: List<Visit>) {
    internal data class Visit(val firstScan: Instant, val nextOwnScan: Instant?)

    internal fun covers(drive: RecordedDrive): Boolean =
        drive.started < at && visits.any { drive.ended >= it.firstScan && (it.nextOwnScan == null || drive.started < it.nextOwnScan) }
}

internal fun Garage.owingHandoversSince(before: Garage, now: Instant): Garage =
    handoversBetween(before, this, now).let { if (it.isEmpty()) this else copy(handovers = handovers + it) }

private fun handoversBetween(before: Garage, after: Garage, now: Instant): List<Handover> = before.cars.mapNotNull { car ->
    val vin = car.vin?.takeIf { car.holdsAnotherCarsVin } ?: return@mapNotNull null
    val gaveItUp = after.car(car.id)?.let { it.vin != vin } == true
    after.carWith(vin)?.takeIf { gaveItUp }?.let { Handover(car.id, it.id, now, car.visitsOf(vin)) }
}

private fun SavedCar.visitsOf(vin: Vin): List<Handover.Visit> {
    val inOrder = scans.sortedBy(Scan::at)
    return inOrder.mapIndexedNotNull { index, scan ->
        val starts = scan.vin == vin && inOrder.getOrNull(index - 1)?.vin != vin
        if (starts) Handover.Visit(scan.at, inOrder.drop(index).firstOrNull { it.vin != vin }?.at) else null
    }
}
