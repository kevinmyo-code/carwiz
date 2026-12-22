package app.otto.model

internal const val COLUMN_BREAK = "  "
private const val BULLETS = "•·*-–—▪◦●✓✔ "
private const val AROUND_CODE = "():.,-–"
private const val LINE_ENDS = " .…:;,-–_|"
private val wrappedCode = Regex("[SPL]([0-9A-Z]{3})A")
private val zeroCode = Regex("0([0-9A-Z]{3})")
private val shortCode = Regex("[0-9A-Z]{3}")
private val looksLikeCode = setOf("4WD", "2WD", "4X4", "4X2", "12V", "360", "1ST", "2ND", "3RD")
private val columnBreak = Regex(" {2,}")
private val endingPrice = Regex(
    "(^|[ .:(])[-+]?(" +
        "[$€£] ?\\d[\\d,.]*|(USD|EUR|GBP|CAD) ?\\d[\\d,.]*|\\d[\\d,.]* ?([$€£]|USD|EUR|GBP|CAD)|" +
        "\\d{1,3}(,\\d{3})+(\\.\\d{2})?|\\d{2,}\\.00|\\d{3,}\\.\\d{2}|no charge|no cost|n/c|included|incl\\.?" +
        ")\\)?$",
    RegexOption.IGNORE_CASE,
)

internal data class SheetCode(val text: String, val certain: Boolean)

internal data class SheetRow(val code: SheetCode?, val name: String, val text: String)

internal fun sheetRows(line: String): List<SheetRow> {
    val words = line.split(' ', ',', ';').filter(String::isNotEmpty)
    val codes = words.mapNotNull(::sheetCode)
    return if (codes.size == words.size) codes.zip(words) { code, word -> SheetRow(code, "", word) } else listOfNotNull(sheetRow(line))
}

private fun sheetRow(line: String): SheetRow? {
    val columns = line.trimStart { it in BULLETS }.split(columnBreak).map(::withoutPrice).filter(String::isNotEmpty)
    val text = columns.joinToString(" ")
    if (columns.isEmpty() || isNotAnOption(columns)) return null
    val first = columns.first().substringBefore(' ')
    val afterCode = columns.first().removePrefix(first).trimStart { it in " $AROUND_CODE" }
    val name = (listOf(afterCode) + columns.drop(1)).filter(String::isNotEmpty).distinctBy(String::lowercase).joinToString(", ")
    val code = sheetCode(first.trim { it in AROUND_CODE })?.takeIf { name.isEmpty() || name.any(Char::isLetter) }
    return if (code == null && text.none(Char::isLetter)) null else SheetRow(code, if (code == null) text else name, text)
}

private fun sheetCode(word: String): SheetCode? {
    val certain = wrappedCode.matchEntire(word)?.takeIf { it.groupValues[1].any(Char::isDigit) } ?: zeroCode.matchEntire(word)
    if (certain != null) return SheetCode(certain.groupValues[1], certain = true)
    return SheetCode(word, certain = false).takeIf { shortCode.matches(word) && word.any(Char::isDigit) && word !in looksLikeCode }
}

private tailrec fun withoutPrice(text: String): String {
    val trimmed = text.trim().trimEnd { it in LINE_ENDS }
    val rest = trimmed.replace(endingPrice, "")
    return if (rest == trimmed) trimmed else withoutPrice(rest)
}
