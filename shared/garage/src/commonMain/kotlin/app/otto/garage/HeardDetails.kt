package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import kotlin.time.Instant

private const val UNNAMED_CAR = "New car"

fun Garage.hear(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>, at: Instant, newCar: CarId): Garage {
    val picked = selected?.takeIf { car(it) != null }
    val id = picked ?: newCar
    val onto = if (picked == null) add(newCar, UNNAMED_CAR) else this
    val told = onto.notKnown(id, notKnown, at).tell(id, details)
    val read = odometer?.let { told.readOdometer(id, OdometerReading(it, at, OdometerSource.Told)) } ?: told
    return read.namedOnceKnown(id)
}

private fun Garage.namedOnceKnown(id: CarId): Garage {
    val car = checkNotNull(car(id)) { "the car Otto heard about is gone" }
    val make = car.details.make
    val model = car.details.model
    return if (car.name == UNNAMED_CAR && make != null && model != null) rename(id, "$make $model") else this
}
