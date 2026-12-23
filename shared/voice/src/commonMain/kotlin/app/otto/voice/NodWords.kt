package app.otto.voice

internal object NodWords {
    private const val MOST_PHRASES = 3
    private val NODS = setOf(
        "yeah", "yea", "yeh", "yep", "yup", "yes", "yes sir", "yessir", "ya", "yah", "mm", "mhm", "mmhm", "mm hm", "hm", "uh huh", "uhhuh", "uh", "um", "er", "erm",
        "ah", "aha", "oh", "ooh", "okay", "ok", "okey", "k", "kay", "mkay", "mm kay", "alright", "all right", "right", "right on", "sure", "true", "gotcha", "i gotcha",
        "got you", "i got you", "got it", "i got it", "i see", "understood", "makes sense", "that makes sense", "makes total sense", "that makes total sense",
        "of course", "for sure", "fair enough", "sounds good", "sounds right", "good to know", "thats good to know", "exactly", "totally", "correct", "definitely", "absolutely",
        "thats right", "thats true", "thats good", "thats great", "thats cool", "thats fine", "thats interesting", "interesting", "cool", "nice", "great", "good",
        "perfect", "awesome", "sweet", "wow", "whoa", "ha", "haha", "go on", "keep going", "can", "lah", "loh", "lor", "orh",
    ).map { wordsIn(it).joinToString(" ") }.toSet()
    private val SPOKEN_NOES = setOf("mm mm", "hm mm", "uh uh").map(::wordsIn).toSet()
    private val longest = NODS.maxOf { wordsIn(it).size }

    fun isNod(said: String): Boolean = !ruledOut(said) && nodsIn(wordsIn(said)).let { !it.isNullOrEmpty() && soundsLikeListening(it) }

    fun mayBecomeNod(soFar: String): Boolean {
        if (ruledOut(soFar)) return false
        val words = wordsIn(soFar)
        return words.isEmpty() || words.indices.any { at -> mayEndInANod(words.take(at), words.drop(at).joinToString(" ")) }
    }

    private fun mayEndInANod(before: List<String>, begun: String): Boolean {
        val nods = nodsIn(before) ?: return false
        return NODS.any { it.startsWith(begun) && soundsLikeListening(nods + it) }
    }

    private fun ruledOut(said: String): Boolean = '?' in said || said.any(::unreadable) || (said.split(' ') + said).any { wordsIn(it) in SPOKEN_NOES }

    private fun unreadable(char: Char) = char.isLetter() && char.lowercaseChar() !in 'a'..'z'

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

    private fun wordsIn(said: String): List<String> = spokenWords(said).map(::endingOnce)

    private fun endingOnce(word: String) = word.trimEnd(word.last()) + word.last()
}
