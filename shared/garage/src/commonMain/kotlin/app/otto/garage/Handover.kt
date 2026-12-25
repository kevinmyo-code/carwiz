package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import kotlin.time.Instant

internal data class Handover(val from: CarId, val to: CarId, private val visits: List<Visit>) {
    data class Visit(val firstScan: Instant, val nextOwnScan: Instant?)

    fun covers(drive: RecordedDrive): Boolean =
        visits.any { drive.ended >= it.firstScan && (it.nextOwnScan == null || drive.started < it.nextOwnScan) }
}

internal fun handoversBetween(before: Garage, after: Garage): List<Handover> = before.cars.mapNotNull { car ->
    val vin = car.vin?.takeIf { car.holdsAnotherCarsVin } ?: return@mapNotNull null
    val gaveItUp = after.car(car.id)?.let { it.vin != vin } == true
    after.carWith(vin)?.takeIf { gaveItUp }?.let { Handover(car.id, it.id, car.visitsOf(vin)) }
}

private fun SavedCar.visitsOf(vin: Vin): List<Handover.Visit> {
    val inOrder = scans.sortedBy(Scan::at)
    return inOrder.mapIndexedNotNull { index, scan ->
        val starts = scan.vin == vin && inOrder.getOrNull(index - 1)?.vin != vin
        if (starts) Handover.Visit(scan.at, inOrder.drop(index).firstOrNull { it.vin != vin }?.at) else null
    }
}
