package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin

sealed interface AdapterPlace {
    data object PickedCar : AdapterPlace

    data object CarWithoutVin : AdapterPlace

    data object NotReadYet : AdapterPlace

    data object NewCar : AdapterPlace

    sealed interface AnotherCar : AdapterPlace

    data class GarageCar(val car: SavedCar) : AnotherCar

    data object GuestCar : AnotherCar

    data class UnknownCar(val read: CarDetails? = null, val likely: SavedCar? = null) : AnotherCar {
        val readAs: String? get() = read?.let(::nameFor)
    }
}

data class OtherCar(val inGarage: CarId?)

internal fun AdapterPlace.otherCar(): OtherCar? = when (this) {
    is AdapterPlace.GarageCar -> OtherCar(car.id)
    is AdapterPlace.UnknownCar -> OtherCar(inGarage = null)
    AdapterPlace.PickedCar, AdapterPlace.CarWithoutVin, AdapterPlace.NotReadYet, AdapterPlace.NewCar, AdapterPlace.GuestCar -> null
}

internal fun Garage.placeOf(linked: LinkedCar, lastRead: CarId?, lookup: VinLookup?): AdapterPlace {
    val picked = ownCar?.let(::car)
    val read = carOn(linked, lastRead)?.let(::car)
    return when {
        read != null && read.id != picked?.id -> AdapterPlace.GarageCar(read)
        read != null || selected is SelectedCar.AnotherCar -> AdapterPlace.PickedCar
        linked is LinkedCar.Guest -> AdapterPlace.GuestCar
        linked is LinkedCar.GaveVin -> {
            val decode = lookup?.takeIf { it.vin == linked.vin }?.decode
            val details = decode?.details
            when {
                picked == null -> AdapterPlace.NewCar
                picked.vin != null || isGone(lastRead) -> AdapterPlace.UnknownCar(details, cars.onlyOneLike(details))
                picked.takes(linked.vin, decode) -> AdapterPlace.PickedCar
                decode == null -> AdapterPlace.NotReadYet
                else -> AdapterPlace.UnknownCar(details, cars.onlyOneLike(details))
            }
        }
        linked == LinkedCar.NotHeard || picked == null -> AdapterPlace.PickedCar
        else -> AdapterPlace.CarWithoutVin
    }
}

internal data class VinLookup(val vin: Vin, val decode: VinDecode) {
    val read: CarDetails? get() = decode.details
}
