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

    data class UnknownCar(val read: CarDetails? = null, val likely: SavedCar? = null, val mayBePicked: Boolean = false) : AnotherCar {
        val readAs: String? get() = read?.let(::nameFor)
    }
}

data class OtherCar(val inGarage: CarId?)

internal fun AdapterPlace.otherCar(): OtherCar? = when (this) {
    is AdapterPlace.GarageCar -> OtherCar(car.id)
    is AdapterPlace.UnknownCar -> OtherCar(inGarage = null)
    AdapterPlace.PickedCar, AdapterPlace.CarWithoutVin, AdapterPlace.NotReadYet, AdapterPlace.NewCar, AdapterPlace.GuestCar -> null
}

internal data class LinkRead(val linked: LinkedCar, val on: CarId?, val lastReadGone: Boolean, val surelyNoVin: Boolean) {
    val identity: LinkedCar get() = on?.let(LinkedCar::Named) ?: linked.givenVin?.let(LinkedCar::GaveVin) ?: LinkedCar.NoVin
}

internal fun Garage.placeOf(heard: LinkRead, lookup: VinLookup?): AdapterPlace {
    val linked = heard.linked
    val picked = ownCar?.let(::car)
    val read = heard.on?.let(::car)
    return when {
        read != null && read.id != picked?.id -> AdapterPlace.GarageCar(read)
        read != null || selected is SelectedCar.AnotherCar -> AdapterPlace.PickedCar
        linked is LinkedCar.Guest -> AdapterPlace.GuestCar
        linked is LinkedCar.GaveVin -> {
            val decode = lookup?.takeIf { it.vin == linked.vin }?.decode
            val details = decode?.details
            val likely = cars.onlyOneLike(details)
            val pickedFits = !heard.lastReadGone && picked?.vin == null && picked?.clashesWith(decode) == false
            when {
                picked == null -> AdapterPlace.NewCar
                pickedFits && decode == null -> AdapterPlace.NotReadYet
                else -> AdapterPlace.UnknownCar(details, likely, mayBePicked = pickedFits && (likely ?: picked).id == picked.id)
            }
        }
        linked == LinkedCar.NotHeard || picked == null -> AdapterPlace.PickedCar
        heard.surelyNoVin && mustGiveItsVin(picked.id) -> AdapterPlace.UnknownCar(likely = onlyCarWithNoVin())
        else -> AdapterPlace.CarWithoutVin
    }
}

internal data class VinLookup(val vin: Vin, val decode: VinDecode) {
    val read: CarDetails? get() = decode.details
}
