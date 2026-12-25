package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin

sealed interface TypedVin {
    data object Empty : TypedVin

    data object NotAVin : TypedVin

    data object InGarage : TypedVin

    data class Ready(val vin: Vin) : TypedVin
}

fun Garage.readTypedVin(id: CarId, text: String): TypedVin {
    if (text.isBlank()) return TypedVin.Empty
    val vin = typedVin(text) ?: return TypedVin.NotAVin
    return if (carWith(vin).let { it == null || it.id == id }) TypedVin.Ready(vin) else TypedVin.InGarage
}

fun Garage.typeVin(id: CarId, text: String): Garage {
    val typed = readTypedVin(id, text) as? TypedVin.Ready ?: return this
    return changeCar(id) { if (it.vinSource == VinSource.Car) it else it.withVin(typed.vin) }.handingOver(typed.vin, id)
}
