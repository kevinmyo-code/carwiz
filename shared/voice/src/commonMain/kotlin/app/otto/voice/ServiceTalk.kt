package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units

internal object ServiceTalk {
    private val ITEMS = mapOf(
        ServiceItem.OilChange to words("oil (and filter )?(change|service)|chang\\w* (my |the |your |its )?oil|oil (was |got |been )?(last )?changed|oil due"),
        ServiceItem.TireRotation to words("t[iy]res? rotat\\w*|rotat\\w* (my |the |your |its )?t[iy]res|t[iy]res (were |got |been )?(last )?rotated"),
        ServiceItem.BrakePads to words("brake pads?|pads"),
    )
    private val HISTORY = words("(service|maintenance) (history|records?|log)|log ?book")
    private val LOOKS_BACK = words("when (did|was|were|is|have)|how long (ago|since)|last time|did (i|we) (ever |already )?(last )?|have (i|we)")
    private val COMING_UP = words("(over)?due(?! to)|coming up|upcoming")
    private val SERVICE = words("service|maintenance")
    private val WHAT_IS_DUE = Regex("\\b(what|what's|whats|what is|anything|anything else) (due|coming up)( next| soon| now)?\\s*([.!?]|$)", RegexOption.IGNORE_CASE)
    private val ADVISES = words("(over)?due(?! to)|worn|needs? (\\w+ ){0,3}(check|inspect|replac|chang|rotat)\\w*")
    private val WORD = Regex("[a-z]+")
    private val TOO_COMMON = setOf("when", "what", "last", "time", "have", "with", "that", "this", "ever", "long", "been", "change", "changed", "replace", "replaced", "done", "engine", "sensor", "front", "rear", "light", "check", "code", "come", "came", "start", "started")
    private const val SHORTEST_WORD = 4

    fun asked(words: String, car: CarSnapshot, units: Units): CallCard? {
        val items = named(words).keys
        return when {
            HISTORY in words -> CarCards.logbook(car, units)
            WHAT_IS_DUE in words || COMING_UP in words && (items.isNotEmpty() || SERVICE in words) -> CarCards.upcoming(car, units, items)
            LOOKS_BACK in words -> lookedBack(words, items, car.ownSetup?.log.orEmpty()).takeIf { it.isNotEmpty() }?.let { CarCards.logbook(car, units, it) }
            else -> null
        }
    }

    fun told(words: String, car: CarSnapshot, units: Units): SpokenCard? {
        val items = named(words)
        val advice = ADVISES.find(words) ?: return null
        if (items.isEmpty()) return null
        val card = CarCards.upcoming(car, units, items.keys) ?: return null
        return SpokenCard(maxOf(advice.range.last, items.values.minOf { it.range.last }) + 1, card)
    }

    private fun named(words: String): Map<ServiceItem, MatchResult> =
        ITEMS.mapNotNull { (item, said) -> said.find(words)?.let { item to it } }.toMap()

    private fun lookedBack(words: String, items: Set<ServiceItem>, log: List<ServiceEntry>): List<ServiceEntry> {
        val newest = log.sortedByDescending { it.done.roughly }
        if (items.isNotEmpty()) return items.mapNotNull { item -> newest.firstOrNull { it.listedItem == item } }
        val said = wordsOf(words)
        val likest = newest.map { it to shared(said, it) }.filter { (_, shared) -> shared.any(::tells) }
            .maxWithOrNull(compareBy({ (_, shared) -> shared.count(::tells) }, { (_, shared) -> shared.size }))
        return listOfNotNull(likest?.first)
    }

    private fun shared(said: Set<String>, entry: ServiceEntry): Set<String> =
        (entry.work as? ServiceWork.Described)?.let { wordsOf(it.text).intersect(said) }.orEmpty()

    private fun wordsOf(text: String): Set<String> = WORD.findAll(text.lowercase()).map { LocalWords.standard(it.value) }.toSet()

    private fun tells(word: String): Boolean = word.length >= SHORTEST_WORD && word !in TOO_COMMON

    private fun words(pattern: String) = Regex("\\b($pattern)\\b", RegexOption.IGNORE_CASE)

    private operator fun Regex.contains(text: String): Boolean = containsMatchIn(text)
}
