package app.otto.ios

import app.otto.model.CarId
import app.otto.voice.KnownCars

internal object NoGarageCars : KnownCars {
    override suspend fun has(car: CarId): Boolean = false
}
