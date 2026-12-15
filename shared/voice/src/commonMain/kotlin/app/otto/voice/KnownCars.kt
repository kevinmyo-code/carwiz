package app.otto.voice

import app.otto.model.CarId

fun interface KnownCars {
    suspend fun has(car: CarId): Boolean
}
