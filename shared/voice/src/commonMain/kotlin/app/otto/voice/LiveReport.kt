package app.otto.voice

import app.otto.model.rounded
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal object LiveReport {
    private const val BLOCK_HEADING = "Live data the app added to this turn. The user did not say it."
    private const val NOT_SIMULTANEOUS = "Values are read one at a time, about a second apart, so they are not simultaneous."
    private const val MEANINGS_FOLLOW = "What the live readings mean right now:"
    private const val SAY_THE_NUMBER = "The user asked about the reading that has a number. Say what it means first, then that number, rounded."
    private val NO_NUMBERS =
        "The numbers are left out on purpose. When the user asks how the car is doing and nothing is off, say so in a few words, and do not go through the readings. " +
            "When the user wants a number, call ${OttoTool.SummarizeLiveData.toolName}."

    fun block(live: LiveWindow, asked: GaugesAsked): LiveBlock {
        val newest = live.series.mapNotNull { series -> series.listed(live.state).lastOrNull()?.let { series to it } }
        val read = newest.filter { (_, point) -> point is LivePoint.Value }.map { (series, _) -> series }
        val unjudged = read.filter { it.judged == null && it.name !in asked.readings }
        val age = newestValueAge(live)
        val text = buildList {
            add(BLOCK_HEADING)
            add(if (live.state is LiveState.Sampling && newest.isNotEmpty()) MEANINGS_FOLLOW else stateLine(live.state) + lastReadings(age))
            newest.filter { (series, _) -> series !in unjudged }.forEach { (series, point) -> add("- ${series.name}: ${series.said(point, series.name in asked.readings)}") }
            if (unjudged.isNotEmpty()) add("Also read, with no normal range to judge them by: ${unjudged.joinToString { it.name }}.")
            notSupportedLine(asked.missing)?.let(::add)
            if (read.isNotEmpty()) add(if (read.any { it.name in asked.readings }) SAY_THE_NUMBER else NO_NUMBERS)
        }.joinToString("\n")
        return LiveBlock(text, age, live.state)
    }

    private fun lastReadings(age: Duration?): String = age?.let { " These are the last readings, ${it.inWholeSeconds} s old." }.orEmpty()

    private fun LiveSeries.said(point: LivePoint, withNumber: Boolean): String = when (point) {
        is LivePoint.Value -> listOfNotNull(judged?.meaning?.words, number(point).takeIf { withNumber }).joinToString()
        is LivePoint.Failed -> "not read (${point.reason})"
    }

    private fun LiveSeries.number(point: LivePoint.Value): String = when {
        judged == null -> amount(point.value)
        judged.averaged -> "averaging ${amount(judged.value)}"
        else -> amount(judged.value)
    }

    private fun LiveSeries.listed(state: LiveState): List<LivePoint> =
        if (state is LiveState.Sampling) points else points.filterIsInstance<LivePoint.Value>()

    private fun newestValueAge(live: LiveWindow): Duration? =
        live.series.mapNotNull { series -> series.points.lastOrNull { it is LivePoint.Value } }.minOfOrNull { live.at - it.at }

    fun summary(live: LiveWindow, seconds: Int): String {
        val since = live.at - seconds.seconds
        val lines = live.series.mapNotNull { series ->
            series.listed(live.state).filter { it.at >= since }.takeIf { it.isNotEmpty() }?.let { "- ${series.name}: ${series.summarized(it, live.at)}" }
        }
        return buildList {
            add(if (lines.isEmpty()) "No live values were recorded in the last $seconds s." else "Live values over the last $seconds s:")
            addAll(lines)
            if (live.state !is LiveState.Sampling) add(stateLine(live.state))
            notSupportedLine(live.state.namesNotSupported)?.let(::add)
            if (lines.isNotEmpty()) add(NOT_SIMULTANEOUS)
        }.joinToString("\n")
    }

    fun stateLine(state: LiveState): String = when (state) {
        LiveState.Starting -> "Live data is still starting. Answer from what you already know for now. Fresh values will be ready later in the call."
        LiveState.NoAdapter -> "Live data is not available: the adapter is not connected."
        LiveState.Guest -> "Live data is not available: this call is about a guest car, and the adapter has not read it in this call."
        is LiveState.InAnotherCar -> "Live data is not available: ${state.reads.whyNotThisCar}."
        is LiveState.CarSilent -> "The car is not answering live data requests (${state.reason}). The ignition may be off."
        LiveState.NothingSupported -> "This car reports none of the live values the app can read, so live data is not available for it."
        is LiveState.Sampling -> "Live data is on, but no value has been read yet."
    }

    private fun notSupportedLine(names: Collection<String>): String? =
        names.takeIf { it.isNotEmpty() }?.let { "Not supported by this car: ${it.joinToString()}." }

    private fun LiveSeries.summarized(points: List<LivePoint>, now: ComparableTimeMark): String {
        val values = points.filterIsInstance<LivePoint.Value>()
        val failed = points.size - values.size
        if (values.isEmpty()) return "none of ${points.size} reads worked, the last said ${points.filterIsInstance<LivePoint.Failed>().last().reason}"
        val low = values.minBy { it.value }
        val high = values.maxBy { it.value }
        val newest = values.last()
        val failures = if (failed > 0) ", $failed of ${points.size} reads failed" else ""
        return "lowest ${amount(low.value)} ${ago(low.at, now)}, highest ${amount(high.value)} ${ago(high.at, now)}, " +
            "newest ${amount(newest.value)} ${ago(newest.at, now)}, ${values.size} readings$failures"
    }

    private fun LiveSeries.amount(value: Double): String = "${value.rounded(decimals, signed)} $unit"

    private fun ago(at: ComparableTimeMark, now: ComparableTimeMark): String = "${(now - at).inWholeSeconds} s ago"
}
