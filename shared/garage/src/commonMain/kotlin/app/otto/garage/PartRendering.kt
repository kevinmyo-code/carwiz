package app.otto.garage

import app.otto.sync.Parts
import kotlinx.serialization.json.JsonPrimitive

internal val introducedBody = JsonPrimitive(true)

internal fun Garage.parts(): Parts = buildMap {
    if (introduced) put(introducedKey, introducedBody)
    cars.forEach { car ->
        car.pieces().forEach { piece -> put(car.accountId.key(piece), piece.body()) }
    }
}

internal fun SavedCar.pieces(): List<CarPiece> = buildList {
    add(CarPiece.Identity(vin))
    if (name != UNNAMED_CAR) add(CarPiece.Named(name, nameByOtto))
    ToldField.entries.mapNotNullTo(this) { it.of(told) }
    notKnown.mapTo(this) { (detail, at) -> CarPiece.NotKnown(detail, at) }
    odometers.told?.let { add(CarPiece.OdometerTold(it, odometers.beforeService)) }
    odometers.car?.let { add(CarPiece.OdometerRead(it, odometers.conflictConfirmed)) }
    maintenance.intervals.mapTo(this) { (item, interval) -> CarPiece.Interval(item, interval) }
    maintenance.notKnown.mapTo(this) { (item, at) -> CarPiece.ServiceNotKnown(item, at) }
    maintenance.offeredAt?.let { add(CarPiece.QuickCheck(it)) }
    receivedAt?.let { add(CarPiece.Received(it)) }
    addAll(maintenance.loggedPieces())
    scans.mapTo(this, CarPiece::Scanned)
    clears.mapTo(this, CarPiece::Cleared)
    diagnoses.mapTo(this, CarPiece::Diagnosed)
    buildSheet?.let { add(CarPiece.LeftFactoryWith(it)) }
}
