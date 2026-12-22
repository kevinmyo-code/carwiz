package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.OdometerReadings
import app.otto.sync.PartKey

internal fun Garage.removing(remove: Set<PartKey>): Garage {
    val gone = cars.filter { it.accountId.key in remove }
    val left = gone.fold(this) { garage, car -> garage.delete(car.id) }
    val owners = remove.mapNotNull(PartKey::owningCar).toSet()
    return left.copy(
        cars = left.cars.map { if (it.accountId.key in owners) it.removing(remove) else it },
        introduced = introduced && introducedKey !in remove,
    )
}

private fun SavedCar.removing(remove: Set<PartKey>): SavedCar {
    val removed = pieces().filter { accountId.key(it) in remove }
    val left = removed.fold(this, SavedCar::without)
    return left.copy(maintenance = left.maintenance.holding(removed.filterIsInstance<CarPiece.Logged>().associate { it.entry to 0 }))
}

private fun SavedCar.without(piece: CarPiece): SavedCar = when (piece) {
    is CarPiece.Identity, is CarPiece.Logged -> this
    is CarPiece.Named -> named(UNNAMED_CAR, byOtto = true)
    is CarPiece.Told -> copy(told = piece.field.copied(CarDetails.None, told))
    is CarPiece.NotKnown -> copy(notKnown = notKnown - piece.detail)
    is CarPiece.OdometerTold -> copy(odometers = OdometerReadings.saved(told = null, odometers.car, odometers.conflictConfirmed, odometers.counted))
    is CarPiece.OdometerRead -> copy(odometers = OdometerReadings.saved(odometers.told, car = null, odometers.conflictConfirmed, odometers.counted))
    is CarPiece.Interval -> copy(maintenance = maintenance.copy(intervals = maintenance.intervals - piece.item))
    is CarPiece.ServiceNotKnown -> copy(maintenance = maintenance.copy(notKnown = maintenance.notKnown - piece.item))
    is CarPiece.QuickCheck -> copy(maintenance = maintenance.copy(offeredAt = null))
    is CarPiece.Scanned -> copy(scans = scans - piece.scan)
    is CarPiece.Cleared -> copy(clears = clears - piece.clear)
    is CarPiece.Diagnosed -> copy(diagnoses = diagnoses - piece.diagnosis)
    is CarPiece.LeftFactoryWith -> copy(buildSheet = null)
}
