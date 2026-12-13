package app.otto.voice

internal object ConsultPhrases {
    private val asks = listOf(
        "deeper look", "deeper dive", "deep dive", "dig deeper", "look deeper", "closer look", "look closer", "second opinion",
        "look into it properly", "look into this properly", "look into it more", "proper look",
    ).map(::words)
    private val pushbacks = listOf(
        "are you sure", "you sure", "dont think thats right", "dont think so", "thats not right", "doesnt sound right", "i doubt",
    ).map(::words)
    private val yeses = setOf("yes", "yeah", "yep", "yes please", "sure", "go ahead", "do it", "please do", "ok go ahead")

    fun asksForADeeperLook(said: String?): Boolean = holdsAny(said, asks)

    fun pushesBack(said: String?): Boolean = holdsAny(said, pushbacks)

    fun isPlainYes(said: String?): Boolean = said?.let { words(it).joinToString(" ") } in yeses

    private fun holdsAny(said: String?, phrases: List<List<String>>): Boolean {
        val heard = said?.let(::words) ?: return false
        return phrases.any { phrase -> (0..heard.size - phrase.size).any { heard.subList(it, it + phrase.size) == phrase } }
    }

    private fun words(text: String): List<String> =
        text.lowercase().replace("'", "").replace("’", "").split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
}
