package app.otto.garage

import app.otto.sync.Parts
import kotlinx.serialization.json.JsonPrimitive

internal val introducedBody = JsonPrimitive(true)

internal fun Garage.parts(): Parts = buildMap {
    if (introduced) put(introducedKey, introducedBody)
    cars.forEach { car ->
        car.pieces().forEach { piece -> piece.body()?.let { put(car.accountId.key(piece), it) } }
    }
}

private fun SavedCar.pieces(): List<CarPiece> = buildList {
    add(CarPiece.Identity(name, vin))
    add(CarPiece.Details(told, notKnown))
    add(CarPiece.Odometer(odometers))
    add(CarPiece.Upkeep(maintenance.notKnown, maintenance.offeredAt, maintenance.intervals))
    addAll(maintenance.loggedPieces())
    scans.mapTo(this, CarPiece::Scanned)
    clears.mapTo(this, CarPiece::Cleared)
    diagnoses.mapTo(this, CarPiece::Diagnosed)
}

internal fun MaintenanceLog.loggedPieces(): List<CarPiece.Logged> {
    val copies = mutableMapOf<String, Int>()
    return entries.map { entry ->
        val text = entryText(entry)
        val copy = (copies[text] ?: 0) + 1
        copies[text] = copy
        CarPiece.Logged(entry, copy)
    }
}
