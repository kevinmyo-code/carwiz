package app.otto.voice

internal object AskedForMore {
    private val asking = Regex(
        listOf(
            "explain",
            "details?",
            "tell me more",
            "more about",
            "walk me through",
            "step by step",
            "the steps",
            "how (do|would|can|should) (i|you|we)",
            "tell me everything",
            "the rest of it",
            "what's the rest",
            "read me the",
            "break it down",
        ).joinToString("|", prefix = "\\b(", postfix = ")\\b"),
    )

    private val onlyOnTheirOwn = setOf("go on", "keep going")
    private val smallWords = setOf("yeah", "yes", "okay", "ok", "sure", "please", "then", "and", "so", "well", "uh", "um", "otto")

    fun heardIn(said: String): Boolean {
        val words = UserCues.wordsOf(said)
        return asking.containsMatchIn(words) || withoutSmallWordsAround(words) in onlyOnTheirOwn
    }

    private fun withoutSmallWordsAround(words: String): String =
        words.split(' ').dropWhile { it in smallWords }.dropLastWhile { it in smallWords }.joinToString(" ")
}
