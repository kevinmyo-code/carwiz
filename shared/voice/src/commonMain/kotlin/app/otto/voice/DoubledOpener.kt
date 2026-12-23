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
        Regex("^\\s*($anOpener($A_PAUSE|\\s+(?=$SO_LEADING_IN|$A_FRESH_START)))$saidByTheSound($SO\\s+(?=$LED_INTO))?", RegexOption.IGNORE_CASE)
    }

    fun cutFrom(answer: String): String = doubled.replaceFirst(answer, "")

    fun mayBeAllOf(answerSoFar: String): Boolean {
        val left = UserCues.wordsOf(cutFrom(answerSoFar))
        return openers.any { it.startsWith(left) || "$OH $it".startsWith(left) }
    }

    private companion object {
        const val OH = "oh"
        const val SO = "so"
        const val A_PAUSE = "([,.!\u2026]+(\\s+|$)|\\s+[-\u2013\u2014]+\\s+|[\u2013\u2014]\\s*)"
        const val LED_INTO = "(the|your?|it|that['\u2019]s|there|here|this|these|they|we|i|my|an?)\\b"
        const val SO_LEADING_IN = "$SO\\s+$LED_INTO"
        const val A_FRESH_START = "(good|great|cool|perfect|let['\u2019]s|let me)\\b"
        val THOUGHTS = listOf("ah", "hmm", "mm", "uh", "um", SO, "well")
        val AGREEMENTS = listOf("okay", "ok", "alright", "all right", "got it", "gotcha")
        val REACTIONS = listOf(OH, "oh no", "oh man", "ugh", "aw", "aw man", "ah man", "man")

        fun anyOf(phrases: List<String>): String = phrases.joinToString("|", "(", ")") { it.replace(" ", "[\\s,-]+") }
    }
}
