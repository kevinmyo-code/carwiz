package app.otto.cartools

import app.otto.garage.SavedGarage
import app.otto.garage.SelectedCar
import app.otto.garage.hear
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.voice.CarDetailsBook
import app.otto.voice.SavedOn
import kotlin.time.Instant

class GarageDetailsBook(
    private val garage: SavedGarage,
    private val now: () -> Instant,
    private val newCarId: () -> CarId,
) : CarDetailsBook {
    override suspend fun lastOdometer(): OdometerReading? = garage.load().let { current -> current.ownCar?.let(current::car)?.odometers?.lastRead }

    override suspend fun save(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>): SavedOn = garage.edit { current ->
        val heard = current.hear(details, odometer, notKnown, now(), newCarId())
        heard to when {
            current.selected is SelectedCar.AnotherCar -> SavedOn.NothingSaved
            heard.ownCar == current.ownCar -> SavedOn.SelectedCar
            else -> SavedOn.NewCar
        }
    }
}
