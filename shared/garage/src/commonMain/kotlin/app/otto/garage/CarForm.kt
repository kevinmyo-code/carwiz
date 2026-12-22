package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.model.VinText
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class CarForm(
    val name: String,
    val vin: String,
    val make: String,
    val model: String,
    val year: String,
    val engine: String,
    val fuel: Fuel?,
    val odometer: String,
)

enum class FormField { Vin, Year, Engine, Odometer }

private const val FIRST_YEAR = 1900
private val LITERS = 0.5..10.0

fun CarForm.wrong(): Set<FormField> = FormField.entries.filter { typed(it).isNotBlank() && read(it) == null }.toSet()

fun Garage.hasVinOf(form: CarForm): Boolean = form.readVin()?.let(::carWith) != null

fun Garage.addByHand(id: CarId, form: CarForm, units: Units, at: Instant): Garage {
    require(form.wrong().isEmpty()) { "the form has fields that do not parse: ${form.wrong()}" }
    val details = CarDetails(form.make.orNull(), form.model.orNull(), form.readYear(), form.readEngine(), form.fuel)
    val told = add(id, form.name.orNull() ?: UNNAMED_CAR, form.readVin()).tell(id, details)
    val read = form.readOdometer()?.let { told.readOdometer(id, OdometerReading(units.distance.toMiles(it), at, OdometerSource.Told)) } ?: told
    return read.namedAfter(id, CarDetails.None)
}

internal fun CarForm.typed(field: FormField): String = when (field) {
    FormField.Vin -> vin
    FormField.Year -> year
    FormField.Engine -> engine
    FormField.Odometer -> odometer
}

private fun CarForm.read(field: FormField): Any? = when (field) {
    FormField.Vin -> readVin()
    FormField.Year -> readYear()
    FormField.Engine -> readLiters()
    FormField.Odometer -> readOdometer()
}

private fun CarForm.readVin(): Vin? = typedVin(vin)

internal fun CarForm.readYear(): Int? = year.trim().toIntOrNull()?.takeIf { it in FIRST_YEAR..nextYear() }

private fun CarForm.readLiters(): Double? = engine.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in LITERS }

internal fun CarForm.readEngine(): Engine? =
    readLiters()?.let { Engine.Combustion(it, null) } ?: Engine.ElectricMotor.takeIf { fuel == Fuel.Electric && engine.isBlank() }

internal fun CarForm.readOdometer(): Int? = typedDistance(odometer)

internal fun typedVin(text: String): Vin? = (VinText.read(text) as? VinText.Valid)?.vin

internal fun typedDistance(text: String): Int? = text.filterNot { it == ',' || it.isWhitespace() }.toIntOrNull()?.takeIf { it >= 0 }

internal fun String.orNull(): String? = trim().ifBlank { null }

private fun nextYear(): Int = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year + 1
