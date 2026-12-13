package app.otto.voice

internal object ConsultPhrases {
    private val asks = listOf(
        "deeper look", "deeper dive", "deep dive", "dig deeper", "look deeper", "closer look", "look closer", "second opinion",
        "look into it properly", "look into this properly", "look into it more", "proper look", "check again", "check it again",
        "checking again", "double check", "another look",
    ).map(::words)
    private val pushbacks = listOf(
        "are you sure", "you sure", "dont think thats right", "dont think so", "thats not right", "doesnt sound right", "i doubt",
    ).map(::words)
    private val negations = setOf("dont", "no", "not", "never", "without", "nah")
    private const val NEGATION_REACH = 4

    fun asksForADeeperLook(said: String?): Boolean {
        val heard = said?.let(::words) ?: return false
        return asks.any { phrase -> heard.startsOf(phrase).any { start -> heard.subList(maxOf(0, start - NEGATION_REACH), start).none(negations::contains) } }
    }

    fun pushesBack(said: String?): Boolean {
        val heard = said?.let(::words) ?: return false
        return pushbacks.any { heard.startsOf(it).isNotEmpty() }
    }

    private fun words(text: String): List<String> =
        text.lowercase().replace("'", "").replace("’", "").split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

    private fun List<String>.startsOf(phrase: List<String>): List<Int> = (0..size - phrase.size).filter { subList(it, it + phrase.size) == phrase }
}
