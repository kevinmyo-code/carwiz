package app.otto.voice

internal object ConsultPhrases {
    private val asks = listOf(
        "deeper look", "deeper dive", "deep dive", "dig deeper", "look deeper", "closer look", "look closer", "second opinion",
        "look into it properly", "look into this properly", "look into it more", "proper look",
    ).map(::words)
    private val requests = listOf(
        "can you", "could you", "would you", "will you", "can i get", "could i get", "can we", "could we", "lets", "please",
        "i want", "i need", "id like", "i would like", "i wanna", "want you to", "need you to", "you should", "how about",
    ).map(::words)
    private val imperativeLeads = setOf("take", "do", "have", "give", "get", "it", "me", "us", "a", "an", "just", "now", "hey", "otto", "and", "so", "then")
    private val pushbacks = listOf(
        "are you sure", "you sure", "dont think thats right", "dont think so", "thats not right", "doesnt sound right", "i doubt",
    ).map(::words)
    private val yeses = listOf(
        "yes", "yeah", "yep", "yup", "sure", "ok", "okay", "alright", "please", "go ahead", "do it", "go for it", "sounds good", "please do",
    ).map(::words)
    private val negations = setOf("dont", "no", "not", "never", "without", "nah", "nope")
    private const val NEGATION_BEFORE = 4
    private const val NEGATION_AFTER = 3

    fun asksForADeeperLook(said: String?): Boolean {
        val heard = said?.let(::words) ?: return false
        val clauses = said.split(Regex("[.,;:!?]+")).map(::words)
        return clauses.any { clause -> asks.any { phrase -> clause.startsOf(phrase).any { asksIn(clause, it) } } } &&
            asks.none { phrase -> heard.startsOf(phrase).any { start -> negatedAround(heard, start, phrase.size) } }
    }

    fun pushesBack(said: String?): Boolean {
        val heard = said?.let(::words) ?: return false
        return pushbacks.any { heard.startsOf(it).isNotEmpty() }
    }

    fun saysYes(said: String?): Boolean {
        val heard = said?.let(::words) ?: return false
        return heard.none(negations::contains) && !pushesBack(said) && yeses.any { heard.startsOf(it).isNotEmpty() }
    }

    fun holdsAnAskPhrase(text: String): Boolean = words(text).let { heard -> asks.any { heard.startsOf(it).isNotEmpty() } }

    fun holdsAYesPhrase(text: String): Boolean = words(text).let { heard -> yeses.any { heard.startsOf(it).isNotEmpty() } }

    private fun asksIn(clause: List<String>, start: Int): Boolean {
        val before = clause.subList(0, start)
        return requests.any { before.startsOf(it).isNotEmpty() } || before.all(imperativeLeads::contains)
    }

    private fun negatedAround(heard: List<String>, start: Int, length: Int): Boolean {
        val end = start + length
        return (heard.subList(maxOf(0, start - NEGATION_BEFORE), start) + heard.subList(end, minOf(heard.size, end + NEGATION_AFTER))).any(negations::contains)
    }

    private fun words(text: String): List<String> =
        text.lowercase().replace("'", "").replace("’", "").split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

    private fun List<String>.startsOf(phrase: List<String>): List<Int> = (0..size - phrase.size).filter { subList(it, it + phrase.size) == phrase }
}
