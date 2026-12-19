package app.otto.model

import kotlin.jvm.JvmInline

@JvmInline
value class Money private constructor(val cents: Long) {
    companion object {
        const val MOST_CENTS = 99_999_999L

        fun ofCents(cents: Long): Money? = cents.takeIf { it in 0..MOST_CENTS }?.let(::Money)

        fun typed(text: String): Money? {
            if (!text.all { it.isDigit() || it in SEPARATORS || it.isWhitespace() || it.category == CharCategory.CURRENCY_SYMBOL }) return null
            val kept = text.filter { it.isDigit() || it in SEPARATORS }
            val point = kept.indexOfLast { it in SEPARATORS }.takeIf { it >= 0 && kept.length - it - 1 in 1..2 }
            val whole = kept.substring(0, point ?: kept.length).filter(Char::isDigit)
            val fraction = point?.let { kept.substring(it + 1).padEnd(2, '0') }.orEmpty()
            if (whole.isEmpty() && fraction.isEmpty() || whole.length > MOST_WHOLE_DIGITS) return null
            return ofCents(whole.ifEmpty { "0" }.toLong() * 100 + fraction.ifEmpty { "0" }.toLong())
        }

        private const val SEPARATORS = ".,"
        private const val MOST_WHOLE_DIGITS = 9
    }
}
