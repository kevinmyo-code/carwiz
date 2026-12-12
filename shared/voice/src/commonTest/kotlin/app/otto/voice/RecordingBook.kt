package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Miles

data class SavedDetails(val details: CarDetails, val odometer: Miles?)

class RecordingBook(private val savesOn: SavedOn = SavedOn.SelectedCar) : CarDetailsBook {
    val saved = mutableListOf<SavedDetails>()

    override suspend fun save(details: CarDetails, odometer: Miles?): SavedOn {
        saved += SavedDetails(details, odometer)
        return savesOn
    }
}
