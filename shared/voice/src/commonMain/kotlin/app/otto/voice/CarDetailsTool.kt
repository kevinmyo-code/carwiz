package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.OdometerCheck
import app.otto.model.Units
import app.otto.model.checkOdometer
import kotlin.time.Instant

internal object CarDetailsTool {
    suspend fun save(arguments: Map<String, String>, book: CarDetailsBook, units: Units, now: Instant): String {
        val heard = CarDetailsArguments.heard(arguments, units, now)
        val check = heard.odometer?.takeUnless { it.confirmed }?.let { checkOdometer(it.miles, book.lastOdometer(), now) } ?: OdometerCheck.Plausible
        val kept = if (check == OdometerCheck.Plausible) heard else heard.copy(odometer = null)
        return listOfNotNull(
            saved(kept, book, units),
            heard.odometer?.let { held(check, it, units) },
            heard.notUnderstood.takeIf { it.isNotEmpty() }?.joinToString(", ", "Not understood, so not saved: ", "."),
        ).joinToString(" ")
    }

    private suspend fun saved(heard: HeardDetails, book: CarDetailsBook, units: Units): String {
        val saved = savedWords(heard, units)
        if (saved.isEmpty() && heard.notKnown.isEmpty()) return "Nothing was saved."
        val added = book.save(heard.details, heard.odometer?.miles, heard.notKnown) == SavedOn.NewCar
        return listOfNotNull(
            "Added the user's first car to the garage.".takeIf { added },
            saved.takeIf { it.isNotEmpty() }?.joinToString(", ", "Saved ", "."),
            heard.notKnown.takeIf { it.isNotEmpty() }?.let(::notKnownWords),
        ).joinToString(" ")
    }

    private fun notKnownWords(details: Set<CriticalDetail>): String =
        details.sorted().joinToString(", ", "Noted that the user does not know the ", ".") { CarDetailsArguments.detailNames.getValue(it) } +
            " Do not ask for it again, and say so when it limits your answer."

    private fun held(check: OdometerCheck, odometer: HeardOdometer, units: Units): String? {
        val said = "${odometer.said} ${units.distance.spoken}"
        val why = when (check) {
            OdometerCheck.Plausible -> return null
            OdometerCheck.FirstReadingTooHigh -> "is more than a car's odometer is likely to show"
            is OdometerCheck.FarBelowLast -> "is far below the last reading, ${spokenReading(check.last, units)}"
            is OdometerCheck.TooFarAboveLast -> "is more than the car could have driven since the last reading, ${spokenReading(check.last, units)}"
        }
        return "The odometer was not saved: $said $why. Check the number with the user. If they confirm it, " +
            "send it again with ${CarDetailsArguments.ODOMETER_CONFIRMED} true."
    }

    private fun savedWords(heard: HeardDetails, units: Units): List<String> = with(heard.details) {
        listOfNotNull(
            make?.let { "make $it" },
            model?.let { "model $it" },
            year?.let { "year $it" },
            engine?.let(::engineWords),
            fuel?.let { "fuel ${it.name}" },
            heard.odometer?.let { "odometer ${it.said} ${units.distance.spoken}" },
        )
    }

    private fun engineWords(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "an electric motor"
        is Engine.Combustion -> "engine ${engine.liters} L" + (engine.cylinders?.let { " with $it cylinders" } ?: "")
    }
}
