package app.otto.model

data class PrintedSheet(val options: List<FactoryOption>, val vin: Vin? = null, val leftOut: Int = 0) {
    init {
        require(options.size <= MOST_OPTIONS) { "a build sheet holds at most $MOST_OPTIONS options" }
    }

    companion object {
        const val MOST_OPTIONS = 150
    }
}

fun printedSheet(lines: List<String>): PrintedSheet {
    val read = lines.flatMap(String::lines).map { splitVins(printable(it.replace("\t", COLUMN_BREAK))) }
    val options = options(read.flatMap { sheetRows(it.rest) }).distinctBy { it.code ?: it.name.lowercase() }
    return PrintedSheet(
        options.take(PrintedSheet.MOST_OPTIONS),
        printedVin(read.flatMap(VinSplit::vins)),
        leftOut = (options.size - PrintedSheet.MOST_OPTIONS).coerceAtLeast(0),
    )
}

private fun options(rows: List<SheetRow>): List<FactoryOption> {
    val listsCodes = rows.any { it.code?.certain == true } || rows.count { it.code != null } * 2 >= rows.size
    val known = if (listsCodes) rows else rows.map { it.copy(code = null) }
    val names = namesOfBareCodes(known)
    return known.filterNot { it in names.values }.mapNotNull { it.option(named = names[it]) }
}

private fun SheetRow.option(named: SheetRow?): FactoryOption? = when {
    code != null && named != null -> FactoryOption.of(code.text, named.text)
    code != null && name.isNotEmpty() -> FactoryOption.of(code.text, name)
    code?.certain != true && text.none(Char::isLetter) -> null
    else -> FactoryOption.of(null, text)
}

private fun namesOfBareCodes(rows: List<SheetRow>): Map<SheetRow, SheetRow> {
    val loose = rows.filter { it.code == null || it.name.isEmpty() }
    val pairs = loose.chunked(2)
    val alternates = pairs.all { it.size == 2 && it[0].code != null && it[1].code == null }
    return if (alternates) pairs.associate { (code, name) -> code to name } else emptyMap()
}
