package app.otto.voice

class ToneTag {
    private val held = StringBuilder()
    private var started = false
    private var lastSpoken: Char? = null
    private var skippingSpace = false
    var head: ToneRead? = null
        private set

    fun feed(delta: String): String = buildString { delta.forEach { step(it, this) } }

    fun end(): String {
        val unclosed = held.toString()
        held.clear()
        settle(DEFAULT)
        return unclosed
    }

    private fun step(char: Char, out: StringBuilder) {
        if (!started && char.isWhitespace()) return
        if (!started && char != OPEN) settle(DEFAULT)
        started = true
        if (held.isEmpty() && char != OPEN) {
            speak(char, out)
            return
        }
        held.append(char)
        when (shape(held)) {
            Shape.Open -> Unit
            Shape.Closed -> closed()
            Shape.NotATag -> letGo(out)
        }
    }

    private fun speak(char: Char, out: StringBuilder) {
        if (skippingSpace && char.isWhitespace()) return
        skippingSpace = false
        out.append(char)
        lastSpoken = char
    }

    private fun closed() {
        val word = held.substring(PREFIX.length, held.length - 1)
        held.clear()
        settle(Tone.known(word)?.let { ToneRead(it, ToneSource.Model) } ?: ToneRead(Tone.of(word), ToneSource.Unknown))
        skippingSpace = lastSpoken?.isWhitespace() ?: true
    }

    private fun letGo(out: StringBuilder) {
        val text = held.toString()
        held.clear()
        settle(DEFAULT)
        speak(text.first(), out)
        text.drop(1).forEach { step(it, out) }
    }

    private fun settle(read: ToneRead) {
        if (head == null) head = read
    }

    private enum class Shape { Open, Closed, NotATag }

    private fun shape(text: CharSequence): Shape {
        if (text.length <= PREFIX.length) return if (PREFIX.startsWith(text, ignoreCase = true)) Shape.Open else Shape.NotATag
        if (!text.startsWith(PREFIX, ignoreCase = true)) return Shape.NotATag
        val last = text.last()
        return when {
            last == CLOSE -> Shape.Closed
            text.length < MOST_CHARS && (last in 'a'..'z' || last in 'A'..'Z' || last in WORD_MARKS) -> Shape.Open
            else -> Shape.NotATag
        }
    }

    private companion object {
        const val OPEN = '['
        const val CLOSE = ']'
        const val PREFIX = "[tone:"
        const val MOST_CHARS = 24
        const val WORD_MARKS = " _-"
        val DEFAULT = ToneRead(Tone.Advisor, ToneSource.Default)
    }
}
