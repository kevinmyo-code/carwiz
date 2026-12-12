package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.OdometerReading
import app.otto.model.Units

internal object CarSetupFacts {
    private val detailWords = mapOf(
        CriticalDetail.Make to "make",
        CriticalDetail.Model to "model",
        CriticalDetail.Year to "year",
        CriticalDetail.Engine to "engine",
        CriticalDetail.Fuel to "fuel type",
        CriticalDetail.Odometer to "odometer reading",
    )

    private val fuelWords = mapOf(
        Fuel.Gasoline to "gasoline",
        Fuel.Diesel to "diesel",
        Fuel.Hybrid to "hybrid",
        Fuel.PlugInHybrid to "plug-in hybrid",
        Fuel.Electric to "electric",
        Fuel.FlexFuel to "flex fuel",
        Fuel.NaturalGas to "natural gas",
        Fuel.Propane to "propane",
        Fuel.Hydrogen to "hydrogen",
    )

    fun lines(setup: CarSetup, units: Units): List<String> = listOfNotNull(
        detailsLine(setup.details),
        setup.odometer?.let { "- Odometer: ${spokenReading(it, units)}." },
        gapsLine(setup.gaps, units),
        setup.notKnown.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", "- Details the user did not know, so do not ask for them yet: ", ".") { detailWords.getValue(it) },
    )

    private fun detailsLine(details: CarDetails): String? {
        val name = listOfNotNull(details.year?.toString(), details.make, details.model).joinToString(" ").ifEmpty { null }
        val parts = listOfNotNull(name, details.engine?.let(::engine), details.fuel?.let(fuelWords::getValue))
        return parts.takeIf { it.isNotEmpty() }?.let { "- Details: ${it.joinToString(", ")}." }
    }

    private fun engine(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "electric motor"
        is Engine.Combustion -> "${engine.liters} L engine" + (engine.cylinders?.let { " with $it cylinders" } ?: "")
    }

    private fun gapsLine(gaps: List<CriticalGap>, units: Units): String? =
        gaps.takeIf { it.isNotEmpty() }?.joinToString(", ", "- Details you still need: ", ".") { gap(it, units) }

    private fun gap(gap: CriticalGap, units: Units): String = when (gap) {
        is CriticalGap.Missing -> detailWords.getValue(gap.detail)
        is CriticalGap.StaleOdometer -> "a new odometer reading (the last, ${spokenReading(gap.last, units)}, is out of date)"
    }
}

internal fun spokenReading(reading: OdometerReading, units: Units): String =
    "${units.distance.fromMiles(reading.miles)} ${units.distance.spoken} on ${reading.at.toString().substringBefore('T')}"
