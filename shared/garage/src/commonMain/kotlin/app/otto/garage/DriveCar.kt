package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin

sealed interface DriveCar {
    data class Likely(val car: CarId?) : DriveCar

    data class Sure(val car: CarId) : DriveCar

    data class New(val vin: Vin) : DriveCar

    data object NotInGarage : DriveCar
}
