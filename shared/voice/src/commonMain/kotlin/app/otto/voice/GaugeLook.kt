package app.otto.voice

import kotlin.time.Duration.Companion.seconds

internal object GaugeLook {
    private val STALE = 5.seconds
    private const val NO_RANGE = 0.5

    fun series(live: LiveWindow, name: String): LiveSeries? = live.series.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun of(live: LiveWindow, name: String): GaugeReading {
        val series = series(live, name) ?: return GaugeReading.NotRead
        val newest = series.points.lastOrNull()
        if (live.state !is LiveState.Sampling || newest !is LivePoint.Value || live.at - newest.at > STALE) return GaugeReading.NotRead
        val values = series.points.filterIsInstance<LivePoint.Value>().map { it.value }
        val low = values.min()
        val high = values.max()
        val fill = if (high > low) (newest.value - low) / (high - low) else NO_RANGE
        return GaugeReading.Read(series.figure(newest.value), series.unit, series.figure(low), series.figure(high), fill)
    }

    fun named(live: LiveWindow, words: String): LiveSeries? {
        val read = live.series.filter { it.points.any { point -> point is LivePoint.Value } }
        return read.filter { words.contains(it.name, ignoreCase = true) }.minByOrNull { words.indexOf(it.name, ignoreCase = true) } ?: read.firstOrNull()
    }

    private fun LiveSeries.figure(value: Double): String = value.rounded(decimals, signed)
}
