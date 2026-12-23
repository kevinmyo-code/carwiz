package app.otto.voice

internal class DoubledOpener(sound: QuickSound) {
    private val soundCarriedAFeeling = sound.kind == ClipKind.UpsetAck
    private val openers = listOf(sound.words) + OPENERS + if (soundCarriedAFeeling) REACTIONS else emptyList()
    private val doubled = run {
        val anOpener = if (soundCarriedAFeeling) anyOf(openers) else "(?!${anyOf(REACTIONS)}\\b)${anyOf(openers)}"
        val saidByTheSound = if (sound.words == SO) "*" else "+"
        Regex("^\\s*($anOpener([,.!\u2026]+(\\s+|$)|\\s+(?=$SO_LEADING_IN)))$saidByTheSound($SO\\s+(?=$LED_INTO))?", RegexOption.IGNORE_CASE)
    }

    fun cutFrom(answer: String): String = doubled.replaceFirst(answer, "")

    fun mayBeAllOf(answerSoFar: String): Boolean {
        val left = UserCues.wordsOf(cutFrom(answerSoFar))
        return openers.any { it.startsWith(left) }
    }

    private companion object {
        const val SO = "so"
        const val LED_INTO = "(the|your?|it|that['\u2019]s|there|here|this|these|they|we|i|my|an?)\\b"
        const val SO_LEADING_IN = "$SO\\s+$LED_INTO"
        val REACTIONS = listOf("oh no", "oh man", "ugh")
        val OPENERS = listOf("oh", "ah", "hmm", "mm", "uh", "um", "okay", "ok", "alright", "all right", "right", "got it", "gotcha", SO, "well")

        fun anyOf(phrases: List<String>): String = phrases.joinToString("|", "(", ")") { it.replace(" ", "[\\s,-]+") }
    }
}
