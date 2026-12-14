package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalGap
import app.otto.model.Fuel
import app.otto.model.OdometerConflict
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object CarSetupFacts {
    val fuelWords = mapOf(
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

    fun lines(setup: CarSetup, units: Units, zone: TimeZone): List<String> = listOfNotNull(
        detailsLine(setup.details),
        ENGINE_NOT_KNOWN.takeIf { setup.details.engine == null && name(setup.details) != null },
        ExactCarFacts.buildLine(setup.details.build),
        ExactCarFacts.decodeLine(setup.decodeWarnings),
        ExactCarFacts.exactLine(setup.exact, setup.details),
        setup.odometer?.let { odometerLine(it, units, zone) },
        setup.odometer?.readings?.conflict?.let { conflictLine(it, units, zone) },
        gapsLine(setup.gaps, units, zone),
        setup.notKnown.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", "- Details the user did not know, so do not ask for them yet: ", ".") { CarDetailsArguments.detailNames.getValue(it) },
    ) + MaintenanceFacts.lines(setup, units, zone)

    private const val ENGINE_NOT_KNOWN = "- Engine: not known."

    fun detailsLine(details: CarDetails): String? {
        val parts = listOfNotNull(name(details), details.engine?.let(ExactCarFacts::engine), details.fuel?.let(fuelWords::getValue))
        return parts.takeIf { it.isNotEmpty() }?.let { "- Details: ${it.joinToString(", ")}." }
    }

    private fun name(details: CarDetails): String? =
        listOfNotNull(details.year?.toString(), details.make, details.model).joinToString(" ").ifEmpty { null }

    private fun odometerLine(odometer: OdometerFacts, units: Units, zone: TimeZone): String? =
        odometer.readings.current?.let { "- Odometer: ${spokenReading(it, units, zone)}, ${age(it.at, odometer.asOf)}." }

    private fun conflictLine(conflict: OdometerConflict, units: Units, zone: TimeZone): String =
        if (conflict.confirmed) confirmedLine(conflict, units, zone) else disagreeLine(conflict, units, zone)

    private fun confirmedLine(conflict: OdometerConflict, units: Units, zone: TimeZone): String =
        "- The user confirmed ${spokenReading(conflict.told, units, zone)}, though the car reports ${spokenReading(conflict.car, units, zone)}. " +
            "Do not raise it again."

    private fun disagreeLine(conflict: OdometerConflict, units: Units, zone: TimeZone): String =
        "- The odometer readings disagree: ${spokenReading(conflict.car, units, zone)}, and ${spokenReading(conflict.told, units, zone)}. " +
            "Go by the car's reading. Mention this once and ask the user which is right: the instrument cluster may have " +
            "been replaced, or miles and kilometres may have been mixed up."

    private fun age(at: Instant, asOf: Instant): String = when (val days = ((asOf - at) / 1.days).toInt()) {
        0 -> "today"
        1 -> "yesterday"
        else -> "$days days ago"
    }

    private fun gapsLine(gaps: List<CriticalGap>, units: Units, zone: TimeZone): String? =
        gaps.takeIf { it.isNotEmpty() }?.joinToString(", ", "- Details you still need, after any safety problem: ", ".") { gap(it, units, zone) }

    private fun gap(gap: CriticalGap, units: Units, zone: TimeZone): String = when (gap) {
        is CriticalGap.Missing -> CarDetailsArguments.detailNames.getValue(gap.detail)
        is CriticalGap.StaleOdometer -> "a new odometer reading (the last, ${spokenReading(gap.last, units, zone)}, is out of date)"
    }
}

private val odometerSources = mapOf(
    OdometerSource.Car to "read from the car",
    OdometerSource.Told to "told by the user",
)

internal fun spokenReading(reading: OdometerReading, units: Units, zone: TimeZone): String =
    "${units.distance.fromMiles(reading.miles)} ${units.distance.spoken} ${odometerSources.getValue(reading.source)} " +
        "on ${reading.at.toString().substringBefore('T')}"
