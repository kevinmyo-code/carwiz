package app.otto.garage

import app.otto.model.CarId
import app.otto.sync.Parts

internal fun Garage.placing(put: Parts): Garage {
    val here = parts()
    val arrived = put.filter { (key, body) -> here[key] != body }.mapNotNull { (key, body) -> readPart(key, body) }
    val met = if (GaragePart.Introduced in arrived) introduce() else this
    return arrived.filterIsInstance<GaragePart.OfCar>()
        .groupBy(GaragePart.OfCar::car, GaragePart.OfCar::piece)
        .entries
        .fold(met) { garage, (car, pieces) -> garage.placing(car, pieces) }
}

private fun Garage.placing(car: AccountCarId, pieces: List<CarPiece>): Garage {
    carSyncedAs(car)?.let { here -> return changeCar(here) { it.placing(pieces) } }
    val identity = pieces.filterIsInstance<CarPiece.Identity>().firstOrNull() ?: return this
    val id = freeIdFor(car)
    val new = SavedCar(id, identity.name, identity.vin, scans = emptyList(), syncedAs = car.takeIf { it.value != id.value }).placing(pieces)
    val placed = copy(cars = cars + new)
    return placed.copy(selected = selected.keeping(selected.kept ?: placed.cars.first().id))
}

private fun Garage.freeIdFor(car: AccountCarId): CarId =
    generateSequence(1) { it + 1 }.map { CarId(if (it == 1) car.value else "${car.value}-$it") }.first { car(it) == null }
