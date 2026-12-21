package app.otto.garage

import app.otto.model.CarId
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
fun newCarId(): CarId = CarId(Uuid.random().toString())
