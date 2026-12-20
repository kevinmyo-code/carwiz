package app.otto.voice

internal object LeakHuntAsk {
    private val PHRASES = listOf(
        "vacuum leak",
        "boost leak",
        "intake leak",
        "vacuum hose",
        "hiss",
    )

    fun asked(words: String): Boolean = PHRASES.any { words.contains(it, ignoreCase = true) }
}
