package app.otto.voice

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal object LiveReport {
    private const val BLOCK_HEADING = "Live data the app added to this turn. The user did not say it."
    private const val NOT_SIMULTANEOUS = "Values are read one at a time, about a second apart, so they are not simultaneous."

    fun block(live: LiveWindow): LiveBlock {
        val newest = live.series.mapNotNull { series -> series.listed(live.state).lastOrNull()?.let { "- ${series.name}: ${series.said(it, live.at)}" } }
        val text = buildList {
            add(BLOCK_HEADING)
            add(stateLine(live.state, hasValues = newest.isNotEmpty()))
            addAll(newest)
            notSupportedLine(live.state)?.let(::add)
            if (newest.isNotEmpty()) add(NOT_SIMULTANEOUS)
        }.joinToString("\n")
        return LiveBlock(text, newestValueAge(live), live.state)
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
            if (live.state !is LiveState.Sampling) add(stateLine(live.state, hasValues = false))
            notSupportedLine(live.state)?.let(::add)
            if (lines.isNotEmpty()) add(NOT_SIMULTANEOUS)
        }.joinToString("\n")
    }

    private fun stateLine(state: LiveState, hasValues: Boolean): String {
        val last = if (hasValues) " These are the last values read." else ""
        return when (state) {
            LiveState.Starting -> "Live data is still starting. Answer from what you already know for now. Fresh values will be ready later in the call.$last"
            LiveState.NoAdapter -> "Live data is not available: the adapter is not connected.$last"
            LiveState.Guest -> "Live data is not available: this call is about a guest car, and the adapter has not read it in this call.$last"
            LiveState.InAnotherCar -> "Live data is not available: the adapter is still plugged into the guest car, so it does not read this car.$last"
            is LiveState.CarSilent -> "The car is not answering live data requests (${state.reason}). The ignition may be off.$last"
            LiveState.NothingSupported -> "This car reports none of the live values the app can read, so live data is not available for it.$last"
            is LiveState.Sampling -> if (hasValues) "Live values now, newest reading of each:" else "Live data is on, but no value has been read yet."
        }
    }

    private fun notSupportedLine(state: LiveState): String? =
        (state as? LiveState.Sampling)?.notSupported?.takeIf { it.isNotEmpty() }?.let { "Not supported by this car: ${it.joinToString()}." }

    private fun LiveSeries.said(point: LivePoint, now: ComparableTimeMark): String = when (point) {
        is LivePoint.Value -> "${amount(point.value)}, ${ago(point.at, now)}"
        is LivePoint.Failed -> "not read (${point.reason}), ${ago(point.at, now)}"
    }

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

internal fun Double.rounded(decimals: Int, signed: Boolean = false): String {
    val scaled = (this * 10.0.pow(decimals)).roundToLong()
    val sign = if (scaled < 0) "-" else if (signed && scaled > 0) "+" else ""
    val digits = abs(scaled).toString().padStart(decimals + 1, '0')
    if (decimals == 0) return "$sign$digits"
    return "$sign${digits.dropLast(decimals)}.${digits.takeLast(decimals)}"
}
