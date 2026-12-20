package app.otto.garage

import app.otto.model.CarId

internal fun carFileKey(car: CarId): String =
    car.value.encodeToByteArray().joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
