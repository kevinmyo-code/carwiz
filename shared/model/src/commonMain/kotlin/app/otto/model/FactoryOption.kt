package app.otto.model

@ConsistentCopyVisibility
data class FactoryOption private constructor(val code: String?, val name: String) {
    companion object {
        const val MOST_CHARS = 100
        private const val MOST_CODE_CHARS = 8

        fun of(code: String?, name: String): FactoryOption? {
            val said = oneLine(name).shortened()
            val coded = code?.let(::oneLine)?.ifEmpty { null }
            return if (said.isEmpty() || coded.orEmpty().length > MOST_CODE_CHARS) null else FactoryOption(coded, said)
        }

        private fun oneLine(text: String): String = printable(text).split(' ').filter(String::isNotEmpty).joinToString(" ")

        private fun String.shortened(): String = if (length <= MOST_CHARS) this else take(MOST_CHARS).dropLastWhile(Char::isHighSurrogate).trimEnd()
    }
}

internal fun printable(text: String): String =
    text.map { if (it.isWhitespace()) ' ' else it }.filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }.joinToString("")
