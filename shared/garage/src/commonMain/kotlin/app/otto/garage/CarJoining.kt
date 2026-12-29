package app.otto.garage

import app.otto.model.Vin
import app.otto.sync.Arriving

internal fun Garage.joining(arriving: Arriving): Garage = arriving.parts.entries
    .filter { (key, _) -> key.accountCar()?.key == key }
    .mapNotNull { (key, body) -> readPart(key, body) as? GaragePart.OfCar }
    .fold(this) { garage, (car, piece) -> (piece as? CarPiece.Identity)?.vin?.let { garage.joining(car, it, arriving) } ?: garage }

private fun Garage.joining(car: AccountCarId, vin: Vin, arriving: Arriving): Garage {
    if (carSyncedAs(car) != null) return this
    val here = cars.firstOrNull { it.ownVin == vin && it.isNewTo(arriving) } ?: return this
    return changeCar(here.id) { it.copy(syncedAs = car) }
}

private fun SavedCar.isNewTo(arriving: Arriving): Boolean = accountId.key.let { it !in arriving.parts && !arriving.synced(it) }
