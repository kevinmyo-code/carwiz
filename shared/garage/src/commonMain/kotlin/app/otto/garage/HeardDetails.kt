package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.known
import kotlin.time.Instant

fun Garage.hear(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>, at: Instant, newCar: CarId): Garage {
    if (selected is SelectedCar.AnotherCar) return this
    val picked = ownCar?.takeIf { car(it) != null }
    val id = picked ?: newCar
    val onto = if (picked == null) add(newCar, UNNAMED_CAR) else this
    val before = checkNotNull(onto.car(id)) { "the car Otto heard about is gone" }.details
    val told = onto.tell(id, details).let { it.notKnown(id, notKnown - it.knownOn(id), at) }
    val read = odometer?.let { told.readOdometer(id, OdometerReading(it, at, OdometerSource.Told)) } ?: told
    return read.namedAfter(id, before)
}

private fun Garage.knownOn(id: CarId): Set<CriticalDetail> = car(id)?.details?.known().orEmpty()
