package app.otto.garage

object Spreadsheet {
    private const val BYTE_ORDER_MARK = "\uFEFF"
    private const val LINE_END = "\r\n"
    private const val FORMULA_STARTS = "=+-@\t\r"
    private val NEEDS_QUOTES = Regex("[\",\r\n]")

    fun csv(rows: List<List<String>>): String = BYTE_ORDER_MARK + rows.joinToString("") { row -> row.joinToString(",", transform = ::cell) + LINE_END }

    private fun cell(text: String): String {
        val plain = if (text.isNotEmpty() && text.first() in FORMULA_STARTS) "'$text" else text
        return if (NEEDS_QUOTES.containsMatchIn(plain)) "\"${plain.replace("\"", "\"\"")}\"" else plain
    }
}
