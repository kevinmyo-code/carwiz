package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.model.isOneTypoFrom

fun SavedCar.hasMistyped(read: Vin): Boolean = vinSource == VinSource.User && vin?.isOneTypoFrom(read) == true

internal fun Garage.fixMistypedVin(car: CarId, read: Vin?): Garage {
    if (read == null || carWith(read) != null) return this
    return changeCar(car) { if (it.hasMistyped(read)) it.withVin(read) else it }
}
