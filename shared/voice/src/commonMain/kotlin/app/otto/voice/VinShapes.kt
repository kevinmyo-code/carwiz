package app.otto.voice

internal object VinShapes {
    private const val LEAST_DIGITS_WHEN_SPACED = 5
    private const val SPACES = "[\\s\u00A0]+"
    private val whole = Regex("""\b(?=[A-HJ-NPR-Z0-9]*\d)[A-HJ-NPR-Z0-9]{17}\b""", RegexOption.IGNORE_CASE)
    private val spaced = Regex("""\b(?:[A-HJ-NPR-Z0-9](?:$SPACES|-)?){16}[A-HJ-NPR-Z0-9]\b""")

    fun isIn(text: String): Boolean = whole.containsMatchIn(text) || spaced.findAll(text).any { looksLikeAVin(it.value) }

    fun without(text: String): String =
        whole.replace(spaced.replace(text) { if (looksLikeAVin(it.value)) "" else it.value }, "")

    private fun looksLikeAVin(spelled: String): Boolean =
        spelled.any { it.isWhitespace() || it == '-' } && spelled.count(Char::isDigit) >= LEAST_DIGITS_WHEN_SPACED
}
