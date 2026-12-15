package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading

interface CarDetailsBook {
    suspend fun lastOdometer(): OdometerReading?

    suspend fun save(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>): SavedOn
}

enum class SavedOn { SelectedCar, NewCar, NothingSaved }
