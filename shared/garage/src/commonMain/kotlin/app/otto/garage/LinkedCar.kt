package app.otto.garage

import app.otto.model.CarId

internal sealed interface LinkedCar {
    data object Unknown : LinkedCar

    data class Own(val car: CarId) : LinkedCar

    data object Guest : LinkedCar
}

internal data class CallCarMark(val guestCalls: Int)

internal val LinkedCar.own: CarId? get() = (this as? LinkedCar.Own)?.car
