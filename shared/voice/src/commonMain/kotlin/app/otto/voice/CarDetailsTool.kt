package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.OdometerCheck
import app.otto.model.Units
import app.otto.model.checkOdometer
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object CarDetailsTool {
    suspend fun save(arguments: Map<String, String>, book: CarDetailsBook, alreadyKnown: Set<CriticalDetail>, units: Units, now: Instant, zone: TimeZone): ToolAnswer {
        val heard = CarDetailsArguments.heard(arguments, units, now, zone).let { it.copy(notKnown = it.notKnown - alreadyKnown) }
        val check = heard.odometer?.takeUnless { it.confirmed }?.let { checkOdometer(it.said.miles, book.lastOdometer(), now) } ?: OdometerCheck.Plausible
        val kept = if (check == OdometerCheck.Plausible) heard else heard.copy(odometer = null)
        val forTheUser = listOfNotNull(
            heard.odometer?.let { held(check, it, units, zone) },
            heard.notUnderstood.takeIf { it.isNotEmpty() }?.joinToString(", ", "Not understood, so not saved: ", "."),
        )
        val saved = savedWords(kept)
        if (saved.isEmpty() && kept.notKnown.isEmpty()) return ToolAnswer.Told((listOf("Nothing was saved.") + forTheUser).joinToString(" "))
        val savedOn = book.save(kept.details, kept.odometer?.said?.miles, kept.notKnown)
        if (savedOn == SavedOn.NothingSaved) return ToolAnswer.Told(CallCarTools.NOT_SAVED)
        val newCar = savedOn == SavedOn.NewCar
        val told = (listOf(savedLine(kept, saved, newCar)) + forTheUser).joinToString(" ")
        if (forTheUser.isNotEmpty()) return ToolAnswer.Told(told)
        return ToolAnswer.Saved(told, CleanSave.Details(newCar, kept.details, kept.odometer?.said, kept.notKnown))
    }

    private fun savedLine(heard: HeardDetails, saved: List<String>, newCar: Boolean): String = listOfNotNull(
        "Added the user's first car to the garage.".takeIf { newCar },
        saved.takeIf { it.isNotEmpty() }?.joinToString(", ", "Saved ", "."),
        heard.notKnown.takeIf { it.isNotEmpty() }?.let(::notKnownWords),
    ).joinToString(" ")

    private fun notKnownWords(details: Set<CriticalDetail>): String =
        details.sorted().joinToString(", ", "Noted that the user does not know the ", ".") { CarDetailsArguments.detailNames.getValue(it) } +
            " Do not ask for it again, and say so when it limits your answer."

    private fun held(check: OdometerCheck, odometer: HeardOdometer, units: Units, zone: TimeZone): String? {
        val said = odometer.said.told
        val why = when (check) {
            OdometerCheck.Plausible -> return null
            OdometerCheck.FirstReadingTooHigh -> "is more than a car's odometer is likely to show"
            is OdometerCheck.FarBelowLast -> "is far below the last reading, ${spokenReading(check.last, units, zone)}"
            is OdometerCheck.TooFarAboveLast -> "is more than the car could have driven since the last reading, ${spokenReading(check.last, units, zone)}"
        }
        return "The odometer was not saved: $said $why. Check the number with the user. If they confirm it, " +
            "send it again with ${CarDetailsArguments.ODOMETER_CONFIRMED} true."
    }

    private fun savedWords(heard: HeardDetails): List<String> = with(heard.details) {
        listOfNotNull(
            make?.let { "make $it" },
            model?.let { "model $it" },
            year?.let { "year $it" },
            engine?.let(::engineWords),
            fuel?.let { "fuel ${it.name}" },
            heard.odometer?.let { "odometer ${it.said.told}" },
        )
    }

    private fun engineWords(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "an electric motor"
        is Engine.Combustion -> listOfNotNull(
            "engine ${engine.liters} L" + (engine.cylinders?.let { " with $it cylinders" } ?: ""),
            engine.induction?.let(ExactCarFacts.inductionWords::getValue),
            engine.family,
        ).joinToString(" ")
    }
}
