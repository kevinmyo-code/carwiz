package app.otto.voice

import app.otto.model.Units
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal object ConsultFacts {
    private const val LIVE_SECONDS = "60"
    private val reads = listOf(
        ModelEvent.ToolCall(OttoTool.ReadFreezeFrame.toolName, emptyMap()),
        ModelEvent.ToolCall(OttoTool.ReadMonitorTests.toolName, emptyMap()),
        ModelEvent.ToolCall(OttoTool.SummarizeLiveData.toolName, mapOf("seconds" to LIVE_SECONDS)),
    )

    suspend fun of(car: CarSnapshot, adapter: AdapterSeen, tools: CarTools, issues: KnownIssues): String = coroutineScope {
        val readings = reads.map { async { tools.run(it, issues).told } }
        (carLines(car) + adapterLine(adapter) + readings.awaitAll()).joinToString("\n")
    }

    fun codes(car: CarSnapshot): List<String> = (car as? CarSnapshot.Scanned)?.codes.orEmpty().map { it.code }

    private fun carLines(car: CarSnapshot): List<String> = when (car) {
        CarSnapshot.NoCar -> emptyList()
        is CarSnapshot.NotScanned -> listOf("Car: ${car.car}.") + setupLines(car.setup) + "Trouble codes: the car has not been scanned yet."
        is CarSnapshot.Scanned -> listOf("Car: ${car.car}.") + setupLines(car.setup) + codesLine(car)
    }

    private fun setupLines(setup: CarSetup): List<String> = listOfNotNull(
        CarSetupFacts.detailsLine(setup.details),
        ExactCarFacts.decodeLine(setup.decodeWarnings),
        ExactCarFacts.exactLine(setup.exact, setup.details),
        setup.odometer?.readings?.current?.let { "- Odometer: ${spokenReading(it, Units.UsCustomary)}." },
    )

    private fun codesLine(car: CarSnapshot.Scanned): String {
        val codes = car.codes.joinToString("; ") { "${it.code} (${it.meaning})" }.ifEmpty { "none" }
        return "Trouble codes from the scan at ${car.at}: $codes."
    }

    private fun adapterLine(adapter: AdapterSeen): String = when (adapter) {
        is AdapterSeen.ConnectedNow -> "OBD adapter: connected now, so the readings below are from this call."
        else -> "OBD adapter: not connected now, so the readings below may be missing."
    }
}
