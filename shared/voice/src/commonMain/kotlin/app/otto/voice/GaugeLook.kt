package app.otto.voice

import kotlin.time.Duration.Companion.seconds

internal object GaugeLook {
    private val STALE = 5.seconds
    private const val NO_RANGE = 0.5
    private const val SHORTEST_WORD = 3
    private val WORD = Regex("[a-z]+")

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
        val said = wordsIn(words)
        val scored = live.series.filter { series -> series.points.any { it is LivePoint.Value } }
            .map { series -> series to wordsIn(series.name).count { name -> said.any { it.startsWith(name) || name.startsWith(it) } } }
            .filter { (_, score) -> score > 0 }
        val best = scored.maxOfOrNull { (_, score) -> score } ?: return null
        return scored.filter { (_, score) -> score == best }.singleOrNull()?.first
    }

    private fun wordsIn(text: String): List<String> = WORD.findAll(text.lowercase()).map { it.value }.filter { it.length >= SHORTEST_WORD }.toList()

    private fun LiveSeries.figure(value: Double): String = value.rounded(decimals, signed)
}
