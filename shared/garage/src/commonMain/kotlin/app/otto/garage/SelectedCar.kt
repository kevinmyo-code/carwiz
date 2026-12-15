package app.otto.garage

import app.otto.model.CarId

sealed interface SelectedCar {
    val ownCar: CarId?

    data class Own(val car: CarId) : SelectedCar {
        override val ownCar: CarId get() = car
    }

    data class AnotherCar(override val ownCar: CarId?) : SelectedCar
}

internal fun SelectedCar?.withOwnCar(car: CarId?): SelectedCar? = when (this) {
    is SelectedCar.AnotherCar -> SelectedCar.AnotherCar(car)
    is SelectedCar.Own, null -> car?.let(SelectedCar::Own)
}
