package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Miles
import app.otto.model.OdometerReading

data class SavedDetails(val details: CarDetails, val odometer: Miles?)

class RecordingBook(private val savesOn: SavedOn = SavedOn.SelectedCar, private val last: OdometerReading? = null) : CarDetailsBook {
    val saved = mutableListOf<SavedDetails>()

    override suspend fun lastOdometer() = last

    override suspend fun save(details: CarDetails, odometer: Miles?): SavedOn {
        saved += SavedDetails(details, odometer)
        return savesOn
    }
}

object NoBook : CarDetailsBook {
    override suspend fun lastOdometer() = error("a live data test read the odometer")

    override suspend fun save(details: CarDetails, odometer: Miles?) = error("a live data test saved car details")
}
