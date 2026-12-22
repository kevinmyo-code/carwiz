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
            "go on",
            "keep going",
            "how (do|would|can|should) (i|you|we)",
            "tell me everything",
            "the rest of it",
            "what's the rest",
            "read me the",
            "break it down",
        ).joinToString("|", prefix = "\\b(", postfix = ")\\b"),
    )

    fun heardIn(said: String): Boolean = asking.containsMatchIn(UserCues.wordsOf(said))
}
