package app.otto.model

private val headingWords = words(
    "a additional and at base build by charge charges code codes cost delivery description destination equipment extra exterior " +
        "factory freight functional handling included information installed interior list manufacturer mechanical msrp name no of on option " +
        "optional options order other page price prices retail safety security serie sheet special standard sticker subtotal suggested the this total " +
        "vehicle window",
)

private val vehicleLabels = setOf(
    "vin", "vin no", "vin number", "type", "type code", "make", "model", "model code", "model year", "year", "series", "e series",
    "chassis", "body type", "body style", "doors", "power", "displacement", "cubical capacity", "prod date", "production date",
    "build date", "date", "plant", "assembly plant", "final assembly point", "order number", "order no", "order date", "stock number",
    "stock no", "serial number", "dealer", "dealer name", "sold to", "ship to", "customer", "address", "phone", "market", "country",
    "odometer", "mileage",
)

private val clearlyOther = listOf(
    "^(vin|v\\.i\\.n\\.)[ :#].*\\d",
    "^(prod\\.?|production|build) date\\b",
    "\\S@\\S+\\.|www\\.|https?:",
    "\\(?\\d{3}\\)?[-. ]\\d{3}[-. ]\\d{4}\\b",
    "^\\d+ .*\\b(street|st|avenue|ave|boulevard|blvd|highway|hwy|parkway|pkwy|rd)\\.?(,.*)?$",
    ", ?[a-z]{2} \\d{5}(-\\d{4})?$",
).map { Regex(it, RegexOption.IGNORE_CASE) }

internal fun isNotAnOption(columns: List<String>): Boolean {
    val text = columns.joinToString(" ")
    val said = words(text)
    return said.isNotEmpty() && headingWords.containsAll(said) || labelOf(columns) in vehicleLabels || clearlyOther.any { it.containsMatchIn(text) }
}

private fun labelOf(columns: List<String>): String? {
    val first = columns.first()
    val label = if (':' in first) first.substringBefore(':') else first.takeIf { columns.size > 1 || !it.any(Char::isDigit) } ?: return null
    return spaced(label)
}

private fun words(text: String): Set<String> = spaced(text).split(' ').filter(String::isNotEmpty).toSet()

private fun spaced(text: String): String = text.lowercase().map { if (it.isLetter()) it else ' ' }.joinToString("").split(' ').filter(String::isNotEmpty).joinToString(" ")
