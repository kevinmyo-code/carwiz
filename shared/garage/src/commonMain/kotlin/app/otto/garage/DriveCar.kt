package app.otto.garage

import app.otto.model.CarId

sealed interface DriveCar {
    data class Likely(val car: CarId?) : DriveCar

    data class Sure(val car: CarId) : DriveCar

    data object NotInGarage : DriveCar
}
