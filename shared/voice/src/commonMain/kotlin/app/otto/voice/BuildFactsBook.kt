package app.otto.voice

import app.otto.model.CarId

fun interface BuildFactsBook {
    suspend fun told(car: CarId)
}
