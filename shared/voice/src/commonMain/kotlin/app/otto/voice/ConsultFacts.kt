package app.otto.voice

import app.otto.model.Units
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.TimeZone

internal object ConsultFacts {
    private const val LIVE_SECONDS = "60"
    private val reads = listOf(
        ModelEvent.ToolCall(OttoTool.ReadFreezeFrame.toolName, emptyMap()),
        ModelEvent.ToolCall(OttoTool.ReadMonitorTests.toolName, emptyMap()),
        ModelEvent.ToolCall(OttoTool.SummarizeLiveData.toolName, mapOf("seconds" to LIVE_SECONDS)),
    )

    suspend fun of(car: CarSnapshot, adapter: AdapterSeen, tools: CarTools, issues: KnownIssues, zone: TimeZone): String = coroutineScope {
        val readings = reads.map { async { tools.run(it, issues).told } }
        (carLines(car, zone) + adapterLine(adapter) + readings.awaitAll()).joinToString("\n")
    }

    fun codes(car: CarSnapshot): List<String> = (car as? CarSnapshot.Scanned)?.codes.orEmpty().map { it.code }

    private fun carLines(car: CarSnapshot, zone: TimeZone): List<String> = when (car) {
        CarSnapshot.NoCar -> emptyList()
        is CarSnapshot.Guest -> listOf(GuestCarFacts.carLine(car.guest)) + GuestVinWords.lines(car.guest)
        is CarSnapshot.NotScanned -> listOf("Car: ${car.car}.") + setupLines(car.setup, zone) + "Trouble codes: the car has not been scanned yet."
        is CarSnapshot.Scanned -> listOf("Car: ${car.car}.") + setupLines(car.setup, zone) + codesLine(car, zone)
    }

    private fun setupLines(setup: CarSetup, zone: TimeZone): List<String> = listOfNotNull(
        CarSetupFacts.detailsLine(setup.details),
        ExactCarFacts.decodeLine(setup.decodeWarnings),
        ExactCarFacts.exactLine(setup.exact, setup.details),
        setup.odometer?.readings?.current?.let { "- Odometer: ${spokenReading(it, Units.UsCustomary, zone)}." },
    )

    private fun codesLine(car: CarSnapshot.Scanned, zone: TimeZone): String =
        "Trouble codes from the scan on ${DayAge.dated(car.at, car.asOf, zone)}: ${car.codesSaid}."

    private fun adapterLine(adapter: AdapterSeen): String {
        val reads = (adapter as? AdapterSeen.ConnectedNow)?.reads ?: return "OBD adapter: not connected now, so the readings below may be missing."
        return when (reads) {
            AdapterReads.ThisCar -> "OBD adapter: connected now, so the readings below are from this call."
            AdapterReads.NoVin, AdapterReads.NewCar -> "OBD adapter: connected now, but it may be plugged into another car, so the readings below may not be this car's."
            AdapterReads.NotReadYet, is AdapterReads.AnotherCar -> "OBD adapter: connected now, but ${reads.whyNotThisCar}."
        }
    }
}
