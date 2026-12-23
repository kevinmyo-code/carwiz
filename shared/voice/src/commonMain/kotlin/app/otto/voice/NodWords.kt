package app.otto.voice

internal object NodWords {
    private const val MOST_PHRASES = 3
    private val NODS = setOf(
        "yeah", "yea", "yep", "yup", "yes", "ya", "yah", "mm", "mmm", "mhm", "mm hm", "mm hmm", "m hm", "hm", "hmm", "uh huh", "uh", "um", "huh",
        "ah", "aha", "oh", "ooh", "okay", "ok", "k", "alright", "all right", "right", "sure", "true", "gotcha", "got it", "i got it", "i see",
        "makes sense", "that makes sense", "of course", "for sure", "fair enough", "sounds good", "good to know", "exactly", "totally", "correct",
        "thats right", "thats true", "thats good", "understood", "interesting", "cool", "nice", "great", "good", "perfect", "awesome",
        "wow", "whoa", "ha", "haha", "go on", "keep going", "lah", "lor", "orh",
    )
    private val SPOKEN_NOES = listOf(listOf("mm", "mm"), listOf("uh", "uh"))
    private val longest = NODS.maxOf { wordsIn(it).size }
    private val beginnings = NODS.map(::wordsIn).flatMap { nod -> (1 until nod.size).map(nod::take) }.toSet()

    fun isNod(said: String): Boolean = !ruledOut(said) && nodsIn(spokenWords(said)).let { !it.isNullOrEmpty() && soundsLikeListening(it) }

    fun mayBecomeNod(soFar: String): Boolean {
        if (ruledOut(soFar)) return false
        val words = spokenWords(soFar)
        if (words.isEmpty()) return soFar.none(Char::isLetter)
        return nodsIn(words)?.let(::soundsLikeListening) == true || beginnings.any { endsWithBeginning(words, it) }
    }

    private fun ruledOut(said: String): Boolean = '?' in said || spokenWords(said).windowed(2).any(SPOKEN_NOES::contains)

    private fun endsWithBeginning(words: List<String>, beginning: List<String>): Boolean {
        if (words.takeLast(beginning.size) != beginning) return false
        val before = nodsIn(words.dropLast(beginning.size)) ?: return false
        return before.size < MOST_PHRASES
    }

    private fun soundsLikeListening(nods: List<String>) = nods.size <= MOST_PHRASES && (nods.size < MOST_PHRASES || nods.distinct().size > 1)

    private fun nodsIn(words: List<String>): List<String>? {
        val nods = mutableListOf<String>()
        var at = 0
        while (at < words.size) {
            val size = (longest downTo 1).firstOrNull { words.drop(at).take(it).joinToString(" ") in NODS } ?: return null
            nods += words.drop(at).take(size).joinToString(" ")
            at += size
        }
        return nods
    }

    private fun wordsIn(phrase: String) = phrase.split(' ')
}
