package app.otto.voice

import app.otto.model.CarId

interface AccountCars {
    suspend fun read(): CarNames
}

interface CarNames {
    fun onAccount(car: CarId): String

    fun onPhone(name: String): CarId
}
