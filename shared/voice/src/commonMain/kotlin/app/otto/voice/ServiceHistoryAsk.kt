package app.otto.voice

internal object ServiceHistoryAsk {
    private val PHRASES = listOf(
        "service history",
        "maintenance history",
        "service record",
        "maintenance record",
        "service log",
        "maintenance log",
    )

    fun asked(words: String): Boolean = PHRASES.any { words.contains(it, ignoreCase = true) }
}
