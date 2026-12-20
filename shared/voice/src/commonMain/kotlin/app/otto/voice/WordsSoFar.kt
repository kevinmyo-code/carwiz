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

    internal fun read(): WordsRead {
        if (guesses <= guessesAtSpeech) return WordsRead.Unknown
        val last = lastWord(text)
        return when {
            last.isEmpty() -> WordsRead.Unknown
            last in OPEN_ENDINGS || readsMidNumberOrCode(last) -> WordsRead.Open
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

        private val NUMBER_WORDS = setOf(
            "zero", "oh", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
            "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety",
            "hundred", "thousand", "million", "point",
        )

        private val CODE_SO_FAR = Regex("[pbcu][0-9][0-9a-f]{0,2}")

        private fun readsMidNumberOrCode(last: String): Boolean =
            last.length == 1 || last.all(Char::isDigit) || last in NUMBER_WORDS || CODE_SO_FAR.matches(last)

        private fun lastWord(text: String): String = text.lowercase().replace('\u2019', '\'')
            .trimEnd { !it.inWord() }
            .takeLastWhile { it.inWord() }

        private fun Char.inWord() = isLetterOrDigit() || this == '\''
    }
}
