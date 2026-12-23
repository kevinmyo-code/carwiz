package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.model.known
import kotlin.time.Instant

fun SavedCar.detailsForm(): CarForm = CarForm(
    name = "",
    vin = "",
    make = details.make.orEmpty(),
    model = details.model.orEmpty(),
    year = details.year?.toString().orEmpty(),
    engine = (details.engine as? Engine.Combustion)?.liters?.toString().orEmpty(),
    fuel = details.fuel,
    odometer = "",
)

fun CarForm.wrongSince(start: CarForm): Set<FormField> = wrong().filterNot { typed(it) == start.typed(it) }.toSet()

fun Garage.editDetails(id: CarId, start: CarForm, form: CarForm, units: Units, at: Instant): Garage {
    require(form.wrongSince(start).isEmpty()) { "the form has fields that do not parse: ${form.wrongSince(start)}" }
    val before = car(id)?.details ?: return this
    val told = changeCar(id) { it.retold(start, form) }
    val read = form.readOdometer()?.let { told.readOdometer(id, OdometerReading(units.distance.toMiles(it), at, OdometerSource.Told)) } ?: told
    return read.namedAfter(id, before)
}

private fun SavedCar.retold(start: CarForm, form: CarForm): SavedCar {
    val typed = CarDetails(form.make.orNull(), form.model.orNull(), form.readYear(), form.readEngine(), form.fuel)
    val now = changedFields(start, form).fold(told) { onto, field -> field.copied(typed, onto) }
    return copy(told = now, notKnown = notKnown - now.known())
}

private fun changedFields(start: CarForm, form: CarForm): List<ToldField> = listOfNotNull(
    ToldField.Make.takeIf { form.make.orNull() != start.make.orNull() },
    ToldField.Model.takeIf { form.model.orNull() != start.model.orNull() },
    ToldField.Year.takeIf { form.year.orNull() != start.year.orNull() },
    ToldField.Engine.takeIf { form.engineTyped() != start.engineTyped() },
    ToldField.Fuel.takeIf { form.fuel != start.fuel },
)

private fun CarForm.engineTyped(): Any = readEngine() ?: engine.trim()
