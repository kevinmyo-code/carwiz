package app.otto.garage

import app.otto.model.CarId

sealed interface AdapterPlace {
    data object PickedCar : AdapterPlace

    data object CarWithoutVin : AdapterPlace

    data object NotReadYet : AdapterPlace

    data object NewCar : AdapterPlace

    sealed interface AnotherCar : AdapterPlace

    data class GarageCar(val car: SavedCar) : AnotherCar

    data object GuestCar : AnotherCar

    data object UnknownCar : AnotherCar
}

internal fun Garage.placeOf(linked: LinkedCar, lastRead: CarId?): AdapterPlace {
    val picked = ownCar?.let(::car)
    val read = carOn(linked, lastRead)?.let(::car)
    return when {
        read != null && read.id != picked?.id -> AdapterPlace.GarageCar(read)
        read != null || selected is SelectedCar.AnotherCar -> AdapterPlace.PickedCar
        linked is LinkedCar.Guest -> AdapterPlace.GuestCar
        linked is LinkedCar.GaveVin -> when {
            picked == null -> AdapterPlace.NewCar
            picked.vin == null && !isGone(lastRead) -> AdapterPlace.PickedCar
            else -> AdapterPlace.UnknownCar
        }
        linked == LinkedCar.NotHeard || picked == null -> AdapterPlace.PickedCar
        else -> AdapterPlace.CarWithoutVin
    }
}
