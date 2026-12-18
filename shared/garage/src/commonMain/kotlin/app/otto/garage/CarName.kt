package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId

internal const val UNNAMED_CAR = "New car"

internal fun Garage.namedAfter(id: CarId, before: CarDetails): Garage {
    val car = car(id) ?: return this
    if (car.name != UNNAMED_CAR && car.name != nameFor(before)) return this
    return nameFor(car.details)?.let { rename(id, it) } ?: this
}

val SavedCar.spokenName: String?
    get() = name.takeIf { it != UNNAMED_CAR && it != nameFor(details) } ?: (details.model ?: details.make)?.let { "the $it" }

private fun nameFor(details: CarDetails): String? = with(details) {
    if (make == null && model == null) null else listOfNotNull(year?.toString(), make, model).joinToString(" ")
}
