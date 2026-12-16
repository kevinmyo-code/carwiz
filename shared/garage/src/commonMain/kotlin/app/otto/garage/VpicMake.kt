package app.otto.garage

private val brandSpelling = mapOf(
    "AMC" to "AMC",
    "BMW" to "BMW",
    "BYD" to "BYD",
    "GMC" to "GMC",
    "MCLAREN" to "McLaren",
    "MG" to "MG",
    "MINI" to "MINI",
    "SRT" to "SRT",
)

internal fun vpicMake(make: String): String =
    if (make != make.uppercase()) make else make.split(' ').joinToString(" ") { word -> word.split('-').joinToString("-", transform = ::spelled) }

private fun spelled(part: String): String = brandSpelling[part] ?: part.lowercase().replaceFirstChar(Char::uppercase)
