package app.otto.voice

import app.otto.model.rounded
import kotlin.time.Duration.Companion.seconds

internal object GaugeLook {
    private val STALE = 5.seconds
    private const val SWEEPS_BETWEEN_READS = 2
    private const val NO_RANGE = 0.5
    private const val SHORTEST_WORD = 3
    private val WORD = Regex("[a-z]+")
    private const val ENOUGH_WORDS = 2
    private val GENERIC = setOf("level", "speed", "load", "temperature", "position", "voltage", "flow", "engine", "vehicle", "long", "short", "term", "bank", "sensor", "air", "control", "module")

    fun series(live: LiveWindow, name: String): LiveSeries? = live.series.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun of(live: LiveWindow, name: String): GaugeReading {
        val series = series(live, name) ?: return GaugeReading.NotRead
        val newest = series.points.lastOrNull()
        if (live.state !is LiveState.Sampling || newest !is LivePoint.Value || live.at - newest.at > staleAfter(live)) return GaugeReading.NotRead
        val values = series.points.filterIsInstance<LivePoint.Value>().map { it.value }
        val low = values.min()
        val high = values.max()
        val fill = if (high > low) (newest.value - low) / (high - low) else NO_RANGE
        return GaugeReading.Read(series.figure(newest.value), series.unit, series.figure(low), series.figure(high), fill)
    }

    private fun staleAfter(live: LiveWindow) = STALE + live.sweepTook * SWEEPS_BETWEEN_READS

    fun named(live: LiveWindow, words: String): LiveSeries? {
        val read = live.series.filter { series -> series.points.any { it is LivePoint.Value } }
        return read.filter { words.contains(it.name, ignoreCase = true) }.minByOrNull { words.indexOf(it.name, ignoreCase = true) }
            ?: scored(read, wordsIn(words))
    }

    private fun scored(read: List<LiveSeries>, said: List<String>): LiveSeries? {
        val matched = read.associateWith { series -> wordsIn(series.name).filter { name -> said.any { it.startsWith(name) || name.startsWith(it) } } }
        val best = matched.values.maxOfOrNull { it.size }?.takeIf { it > 0 } ?: return null
        val top = matched.filterValues { it.size == best }.keys.singleOrNull() ?: return null
        val telling = matched.getValue(top).any { word -> word !in GENERIC && read.count { word in wordsIn(it.name) } == 1 }
        return top.takeIf { best >= ENOUGH_WORDS || telling }
    }

    private fun wordsIn(text: String): List<String> = WORD.findAll(text.lowercase()).map { it.value }.filter { it.length >= SHORTEST_WORD }.toList()

    private fun LiveSeries.figure(value: Double): String = value.rounded(decimals, signed)
}
