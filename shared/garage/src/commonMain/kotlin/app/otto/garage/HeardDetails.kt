package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.OdometerReading

private const val UNNAMED_CAR = "New car"

fun Garage.hear(details: CarDetails, reading: OdometerReading?, newCar: CarId): Garage {
    val picked = selected?.takeIf { car(it) != null }
    val id = picked ?: newCar
    val onto = if (picked == null) add(newCar, nameFrom(details)) else this
    val told = onto.tell(id, details)
    return reading?.let { told.readOdometer(id, it) } ?: told
}

private fun nameFrom(details: CarDetails): String =
    listOfNotNull(details.make, details.model).joinToString(" ").ifEmpty { UNNAMED_CAR }
