package app.otto.voice

import app.otto.model.Units

internal data class SpokenCard(val heardAt: Int, val card: CallCard)

internal object SpokenCardFinder {
    private val SENTENCE = Regex("[^.!?\\n]+")
    private val RPM = Regex("\\brpm\\b", RegexOption.IGNORE_CASE)
    private const val ENGINE_SPEED = "engine speed"

    fun find(words: String, on: CarOnCall, live: LiveWindow, units: Units): List<SpokenCard> {
        val upkeep = SENTENCE.findAll(words).mapNotNull { sentence ->
            ServiceTalk.told(sentence.value, on.car, units)?.let { it.copy(heardAt = it.heardAt + sentence.range.first) }
        }
        return listOfNotNull(gauge(words, on.car, live)) + upkeep
    }

    private fun gauge(words: String, car: CarSnapshot, live: LiveWindow): SpokenCard? {
        if (live.state !is LiveState.Sampling || FreezeFrameTalk.told(words, car) != null) return null
        val (at, name) = live.series.mapNotNull { series -> endOf(series.name, words)?.let { it to series.name } }.minByOrNull { it.first } ?: return null
        val reading = GaugeLook.of(live, name).takeIf { it is GaugeReading.Read } ?: return null
        return SpokenCard(at, CallCard.Gauge(name, reading))
    }

    private fun endOf(name: String, words: String): Int? {
        val spelled = name.split(" ").joinToString(" ") { word -> LocalWords.spellings(word).joinToString("|", "(", ")", transform = Regex::escape) }
        val named = Regex("\\b$spelled\\b", RegexOption.IGNORE_CASE).find(words)
        val said = named ?: RPM.find(words).takeIf { name.equals(ENGINE_SPEED, ignoreCase = true) }
        return said?.let { it.range.last + 1 }
    }
}

internal class SpokenCards {
    private data class Waiting(val heardAt: Int, val card: CallCard, val owner: CardOwner)

    private var waiting = emptyList<Waiting>()

    fun turnStarted() {
        waiting = emptyList()
    }

    fun said(cards: List<SpokenCard>, from: Int, owner: CardOwner) {
        waiting = (waiting + cards.map { Waiting(from + it.heardAt, it.card, owner) }).sortedBy { it.heardAt }
    }

    fun heard(chars: Int, onCall: CardOwner): List<CallCard> {
        val (due, later) = waiting.partition { it.heardAt <= chars }
        waiting = later
        return due.filter { it.owner == onCall }.map { it.card }
    }
}
