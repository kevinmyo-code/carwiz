package app.otto.car

import app.otto.model.CarId
import java.util.UUID

fun newCarId(): CarId = CarId(UUID.randomUUID().toString())
