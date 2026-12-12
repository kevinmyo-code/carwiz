package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import kotlin.time.Instant

private const val UNNAMED_CAR = "New car"

fun Garage.hear(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>, at: Instant, newCar: CarId): Garage {
    val picked = selected?.takeIf { car(it) != null }
    val id = picked ?: newCar
    val onto = if (picked == null) add(newCar, nameFrom(details)) else this
    val told = onto.notKnown(id, notKnown, at).tell(id, details)
    return odometer?.let { told.readOdometer(id, OdometerReading(it, at)) } ?: told
}

private fun nameFrom(details: CarDetails): String =
    listOfNotNull(details.make, details.model).joinToString(" ").ifEmpty { UNNAMED_CAR }
