package app.otto.voice

import kotlin.concurrent.Volatile

class WordsSoFar {
    @Volatile private var text = ""
    @Volatile private var guesses = 0
    @Volatile private var guessesAtSpeech = 0
    @Volatile internal var timesUserSpoke = 0
        private set

    fun heard(text: String) {
        this.text = text
        guesses++
    }

    fun userSpoke() {
        timesUserSpoke++
    }

    internal fun speechHeard() {
        guessesAtSpeech = guesses
    }

    internal fun read(): WordsRead {
        if (guesses <= guessesAtSpeech) return WordsRead.Unknown
        val last = lastWord(text)
        return when {
            last.isEmpty() -> WordsRead.Unknown
            last in OPEN_ENDINGS -> WordsRead.Open
            else -> WordsRead.Finished
        }
    }

    companion object {
        private val OPEN_ENDINGS = setOf(
            "and", "or", "but", "so", "because", "cause", "cuz", "if", "then", "than", "as", "also", "plus",
            "the", "a", "an", "to", "of", "for", "with", "from", "by", "at", "into", "onto", "about", "like",
            "my", "your", "our", "their", "his", "her", "its", "is", "are", "was", "were", "be",
            "which", "who", "whose", "when", "where", "while", "whether",
            "um", "uh", "uhm", "umm", "er", "erm", "hmm", "mm",
        )

        private fun lastWord(text: String): String = text.lowercase().replace('\u2019', '\'')
            .trimEnd { !it.inWord() }
            .takeLastWhile { it.inWord() }

        private fun Char.inWord() = isLetterOrDigit() || this == '\''
    }
}
