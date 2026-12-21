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
    fun removed(kind: PieceKind) = PartKey(accountId.key.names + kind.wire) in remove
    fun removed(piece: CarPiece) = accountId.key(piece) in remove
    val details = removed(PieceKind.Details)
    val upkeep = removed(PieceKind.Upkeep)
    return copy(
        told = if (details) CarDetails.None else told,
        notKnown = if (details) emptyMap() else notKnown,
        odometers = if (removed(PieceKind.Odometer)) OdometerReadings.None else odometers,
        maintenance = (if (upkeep) MaintenanceLog() else maintenance).copy(entries = maintenance.loggedPieces().filterNot(::removed).map { it.entry }),
        scans = scans.filterNot { removed(CarPiece.Scanned(it)) },
        clears = clears.filterNot { removed(CarPiece.Cleared(it)) },
        diagnoses = diagnoses.filterNot { removed(CarPiece.Diagnosed(it)) },
    )
}
