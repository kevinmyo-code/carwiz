package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Miles

object NoDetailsBook : CarDetailsBook {
    override suspend fun lastOdometer() = error("this test reads no odometer")

    override suspend fun save(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>) = error("this test saves no car details")
}
