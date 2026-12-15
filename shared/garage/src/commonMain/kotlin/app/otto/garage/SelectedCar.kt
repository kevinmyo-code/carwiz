package app.otto.garage

import app.otto.model.CarId

sealed interface SelectedCar {
    data class Own(val car: CarId) : SelectedCar

    data class AnotherCar(val returnsTo: CarId?) : SelectedCar
}

internal val SelectedCar?.kept: CarId?
    get() = when (this) {
        is SelectedCar.Own -> car
        is SelectedCar.AnotherCar -> returnsTo
        null -> null
    }

internal fun SelectedCar?.keeping(car: CarId?): SelectedCar? = when (this) {
    is SelectedCar.AnotherCar -> SelectedCar.AnotherCar(car)
    is SelectedCar.Own, null -> car?.let(SelectedCar::Own)
}
