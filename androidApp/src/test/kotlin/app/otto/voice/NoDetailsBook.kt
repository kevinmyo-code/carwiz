package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Miles

object NoDetailsBook : CarDetailsBook {
    override suspend fun lastOdometer() = error("this test reads no odometer")

    override suspend fun save(details: CarDetails, odometer: Miles?) = error("this test saves no car details")
}
