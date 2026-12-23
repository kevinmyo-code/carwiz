package app.otto.voice

internal class DoubledOpener(sound: QuickSound) {
    private val openers = listOf(sound.words) + THOUGHTS + when (sound.kind) {
        ClipKind.QuestionAck -> emptyList()
        ClipKind.UpsetAck -> AGREEMENTS + REACTIONS
        else -> AGREEMENTS
    }
    private val doubled = run {
        val anOpener = "($OH[\\s,-]+)?${anyOf(openers)}"
        val saidByTheSound = if (sound.words == SO) "*" else "+"
        Regex("^\\s*($anOpener([,.!\u2026]+(\\s+|$)|\\s+(?=$SO_LEADING_IN)))$saidByTheSound($SO\\s+(?=$LED_INTO))?", RegexOption.IGNORE_CASE)
    }

    fun cutFrom(answer: String): String = doubled.replaceFirst(answer, "")

    fun mayBeAllOf(answerSoFar: String): Boolean {
        val left = UserCues.wordsOf(cutFrom(answerSoFar))
        return openers.any { it.startsWith(left) || "$OH $it".startsWith(left) }
    }

    private companion object {
        const val OH = "oh"
        const val SO = "so"
        const val LED_INTO = "(the|your?|it|that['\u2019]s|there|here|this|these|they|we|i|my|an?)\\b"
        const val SO_LEADING_IN = "$SO\\s+$LED_INTO"
        val THOUGHTS = listOf("ah", "hmm", "mm", "uh", "um", SO, "well")
        val AGREEMENTS = listOf("okay", "ok", "alright", "all right", "got it", "gotcha")
        val REACTIONS = listOf(OH, "oh no", "oh man", "ugh")

        fun anyOf(phrases: List<String>): String = phrases.joinToString("|", "(", ")") { it.replace(" ", "[\\s,-]+") }
    }
}
