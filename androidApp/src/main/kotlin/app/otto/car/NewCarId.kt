package app.otto.car

import app.otto.garage.CarId
import java.util.UUID

fun newCarId(): CarId = CarId(UUID.randomUUID().toString())
