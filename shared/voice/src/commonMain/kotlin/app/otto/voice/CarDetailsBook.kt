package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Miles

fun interface CarDetailsBook {
    suspend fun save(details: CarDetails, odometer: Miles?): SavedOn
}

enum class SavedOn { SelectedCar, NewCar }
