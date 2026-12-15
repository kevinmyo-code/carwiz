package app.otto.voice

import app.otto.model.CarId

sealed interface PastCallCar {
    data class Own(val id: CarId) : PastCallCar

    data object NoCar : PastCallCar

    data object Guest : PastCallCar

    data object Changed : PastCallCar
}
