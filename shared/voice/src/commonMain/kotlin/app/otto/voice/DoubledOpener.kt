package app.otto.voice

internal class DoubledOpener(sound: Clip) {
    private val soundWords = UserCues.wordsOf(sound.words)
    private val doubled = run {
        val openers = (listOf(soundWords) + OPENERS).joinToString("|") { it.replace(" ", "[\\s,-]+") }
        val saidByTheSound = if (soundWords == SO) "*" else "+"
        Regex("^\\s*(($openers)([,.!\u2026]+(\\s+|$)|\\s+(?=$SO_LEADING_IN)))$saidByTheSound($SO\\s+(?=$LED_INTO))?", RegexOption.IGNORE_CASE)
    }

    fun cutFrom(answer: String): String = doubled.replaceFirst(answer, "")

    private companion object {
        const val SO = "so"
        const val LED_INTO = "(the|your?|it|that['\u2019]s|there|here|this|these|they|we|i|my|an?)\\b"
        const val SO_LEADING_IN = "$SO\\s+$LED_INTO"
        val OPENERS = listOf(
            "oh no", "oh man", "oh", "ah", "hmm", "mm", "uh", "um", "ugh", "okay", "ok", "alright", "all right", "right", "got it", "gotcha", SO, "well",
        )
    }
}
