package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.EstimateBasis
import app.otto.model.Fuel
import app.otto.model.OdometerConflict
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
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
        FactoryOptionFacts.line(setup.factoryOptions),
        ExactCarFacts.decodeLine(setup.decodeWarnings),
        ExactCarFacts.exactLine(setup.exact, setup.details),
        setup.odometer?.let { odometerLine(it, units, zone) },
        setup.odometer?.readings?.conflict?.let { conflictLine(it, units, zone) },
        readFirstLine(setup.readFirst),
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

    private fun odometerLine(odometer: OdometerFacts, units: Units, zone: TimeZone): String? = odometer.readings.current?.let {
        "- Odometer: ${spokenReading(it, units, zone)}, ${DayAge.age(it.at, odometer.asOf, zone)}." + estimateNote(odometer.readings, units, zone)
    }

    private fun estimateNote(readings: OdometerReadings, units: Units, zone: TimeZone): String {
        val basis = readings.estimated?.basis ?: return ""
        val told = checkNotNull(readings.told) { "an estimate starts at a told reading" }
        return " This is an estimate: ${spokenReading(told, units, zone)}, plus ${estimateParts.getValue(basis)}. Say \"about\" with it."
    }

    private fun conflictLine(conflict: OdometerConflict, units: Units, zone: TimeZone): String =
        if (conflict.confirmed) confirmedLine(conflict, units, zone) else disagreeLine(conflict, units, zone)

    private fun confirmedLine(conflict: OdometerConflict, units: Units, zone: TimeZone): String =
        "- The user confirmed ${spokenReading(conflict.told, units, zone)}, though the car reports ${spokenReading(conflict.car, units, zone)}. " +
            "Do not raise it again."

    private fun disagreeLine(conflict: OdometerConflict, units: Units, zone: TimeZone): String =
        "- The odometer readings disagree: ${spokenReading(conflict.car, units, zone)}, and ${spokenReading(conflict.told, units, zone)}. " +
            "Go by the car's reading. Mention this once and ask the user which is right: the instrument cluster may have " +
            "been replaced, or miles and kilometres may have been mixed up."

    private fun readFirstLine(details: List<CriticalDetail>): String? =
        details.takeIf { it.isNotEmpty() }?.joinToString(", ", "- The adapter has not read this car yet, so its VIN is not known. Its VIN gives the ", ". ") {
            CarDetailsArguments.detailNames.getValue(it)
        }?.plus(
            "Do not ask for these yet. After any safety problem, ask once whether the adapter is plugged in. If it is, read the car " +
                "with ${OttoTool.ConnectAdapter.toolName}. Ask the user for them only if there is no adapter, or the read did not get the VIN.",
        )

    private fun gapsLine(gaps: List<CriticalGap>, units: Units, zone: TimeZone): String? =
        gaps.takeIf { it.isNotEmpty() }?.joinToString(", ", "- Details you still need, after any safety problem: ", ".") { gap(it, units, zone) }

    private fun gap(gap: CriticalGap, units: Units, zone: TimeZone): String = when (gap) {
        is CriticalGap.Missing -> CarDetailsArguments.detailNames.getValue(gap.detail)
        is CriticalGap.StaleOdometer -> "a new odometer reading (the last, ${spokenReading(gap.last, units, zone)}, is out of date)"
    }
}

private val estimateParts = mapOf(
    EstimateBasis.DistanceCount to "the distance the car reports since",
    EstimateBasis.RecordedDrives to "the drives you recorded since, so the real mileage can be higher",
)

private val odometerSources = mapOf(
    OdometerSource.Car to "read from the car",
    OdometerSource.Told to "told by the user",
    OdometerSource.Estimated to "estimated",
)

internal fun spokenReading(reading: OdometerReading, units: Units, zone: TimeZone): String =
    "${units.distance.fromMiles(reading.miles)} ${units.distance.spoken} ${odometerSources.getValue(reading.source)} " +
        "on ${CalendarDay.onPhone(reading.at, zone)}"
