package app.otto.voice

object TypedMessage {
    const val MAX_CHARS = 2_000

    fun capped(text: String): String {
        if (text.length <= MAX_CHARS) return text
        val cut = text.take(MAX_CHARS)
        return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }
}
