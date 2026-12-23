package app.otto.voice

internal class PlainWords {
    private val held = StringBuilder()
    private var last = '\n'

    fun feed(text: String): String = buildString { text.forEach { append(step(it)) } }

    fun end(): String {
        val rest = if (holdsDash()) "" else held.toString()
        held.clear()
        last = '\n'
        return rest
    }

    private fun step(char: Char): String {
        if (char in MARKUP) return ""
        if (waits(char)) {
            held.append(char)
            return ""
        }
        val words = between(char) + char
        held.clear()
        last = words.lastOrNull { it !in SentenceSplitter.CLOSERS } ?: last
        return words
    }

    private fun waits(char: Char): Boolean = when {
        char == '-' || char in DASHES -> true
        char == '\n' || !char.isWhitespace() -> false
        else -> held.isNotEmpty() || !last.isWhitespace() && last !in MARKS
    }

    private fun between(next: Char): String = when {
        !holdsDash() -> held.toString()
        last.isWhitespace() || next in NO_PAUSE_BEFORE -> ""
        last in MARKS -> " "
        isRangeTo(next) -> " to "
        else -> ", "
    }

    private fun holdsDash(): Boolean = held.any { it in DASHES } || "--" in held

    private fun isRangeTo(next: Char): Boolean =
        last.isDigit() && (next.isDigit() || next in NUMBER_STARTS) && (EN_DASH in held || held.none { it.isWhitespace() })

    private companion object {
        const val MARKUP = "*`"
        const val EN_DASH = '–'
        const val DASHES = "—–"
        const val MARKS = SentenceSplitter.SENTENCE_ENDS + ",;:"
        const val NO_PAUSE_BEFORE = "\n,!?;:"
        const val NUMBER_STARTS = "$."
    }
}
