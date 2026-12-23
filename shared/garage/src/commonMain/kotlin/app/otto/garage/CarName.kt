package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId

internal const val UNNAMED_CAR = "New car"

fun givenNameOrUnnamed(name: String?): String = name?.trim()?.ifEmpty { null } ?: UNNAMED_CAR

internal fun Garage.namedAfter(id: CarId, before: CarDetails): Garage {
    val car = car(id)?.takeIf { it.nameByOtto } ?: return this
    if (car.name != UNNAMED_CAR && car.details == before) return this
    val made = nameFor(car.details) ?: return this
    return changeCar(id) { it.named(made, byOtto = true) }
}

internal fun SavedCar.named(name: String, byOtto: Boolean): SavedCar = copy(name = name, nameByOtto = byOtto || name == UNNAMED_CAR)

internal val SavedCar.nameFitsDetails: Boolean get() = name == nameFor(details)

val SavedCar.spokenName: String?
    get() = name.takeIf { it != UNNAMED_CAR && !nameFitsDetails } ?: (details.model ?: details.make)?.let { "the $it" }

internal fun nameFor(details: CarDetails): String? = with(details) {
    if (make == null && model == null) null else listOfNotNull(year?.toString(), make, model).joinToString(" ")
}
