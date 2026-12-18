package app.otto.voice

import kotlin.concurrent.Volatile

class WordsSoFar {
    @Volatile private var text = ""
    @Volatile private var guesses = 0
    @Volatile private var guessesAtSpeech = 0

    fun heard(text: String) {
        this.text = text
        guesses++
    }

    internal fun speechHeard() {
        guessesAtSpeech = guesses
    }

    internal fun lookFinished(): Boolean = guesses > guessesAtSpeech && endsClosed(text)

    companion object {
        private val OPEN_ENDINGS = setOf(
            "and", "or", "but", "so", "because", "cause", "cuz", "if", "then", "than", "as", "also", "plus",
            "the", "a", "an", "to", "of", "for", "with", "from", "by", "at", "into", "onto", "about", "like",
            "my", "your", "our", "their", "his", "her", "its", "is", "are", "was", "were", "be",
            "which", "who", "whose", "when", "where", "while", "whether",
            "um", "uh", "uhm", "umm", "er", "erm", "hmm", "mm",
        )

        internal fun endsClosed(text: String): Boolean = lastWord(text).let { it.isNotEmpty() && it !in OPEN_ENDINGS }

        private fun lastWord(text: String): String = text.lowercase().replace('\u2019', '\'')
            .trimEnd { !it.inWord() }
            .takeLastWhile { it.inWord() }

        private fun Char.inWord() = isLetterOrDigit() || this == '\''
    }
}
