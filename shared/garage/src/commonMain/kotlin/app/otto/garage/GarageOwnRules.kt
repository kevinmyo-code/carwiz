package app.otto.garage

import app.otto.model.CriticalDetail
import app.otto.model.known

internal fun Garage.underOwnRules(): Garage = handingOverMixedUpVins().run { copy(cars = cars.map(SavedCar::underOwnRules)) }

private fun SavedCar.underOwnRules(): SavedCar = copy(
    notKnown = notKnown - answeredSince(),
    diagnoses = diagnoses.underOwnRules(),
    maintenance = maintenance.underOwnRules(),
    buildSheet = buildSheet?.takeIf { it.fits(vin) },
)

private fun SavedCar.answeredSince(): Set<CriticalDetail> {
    val saidAt = notKnown[CriticalDetail.Odometer] ?: return told.known()
    val readSince = odometers.newest?.let { it.at.toEpochMilliseconds() >= saidAt.toEpochMilliseconds() } ?: false
    return if (readSince) told.known() + CriticalDetail.Odometer else told.known()
}
