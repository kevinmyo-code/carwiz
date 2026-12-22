package app.otto.garage

import app.otto.model.CriticalDetail
import app.otto.model.known

internal fun Garage.underOwnRules(): Garage = copy(cars = cars.map(SavedCar::underOwnRules))

private fun SavedCar.underOwnRules(): SavedCar = copy(
    notKnown = notKnown - answeredSince(),
    scans = scans.takeLast(SavedCar.SCANS_KEPT),
    diagnoses = diagnoses.underOwnRules(),
    maintenance = maintenance.underOwnRules(),
)

private fun SavedCar.answeredSince(): Set<CriticalDetail> {
    val saidAt = notKnown[CriticalDetail.Odometer] ?: return told.known()
    val readSince = odometers.newest?.let { it.at.toEpochMilliseconds() >= saidAt.toEpochMilliseconds() } ?: false
    return if (readSince) told.known() + CriticalDetail.Odometer else told.known()
}
