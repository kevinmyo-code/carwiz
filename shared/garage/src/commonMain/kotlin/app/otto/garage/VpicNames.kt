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

private val placeSpelling = mapOf("SMYMA" to "Smyrna") + setOf("OF", "AND", "THE", "DE", "DO", "DA", "DEL").associateWith(String::lowercase)

internal fun vpicMake(make: String): String = named(make, brandSpelling)

internal fun vpicPlace(place: String): String? =
    place.substringBefore('(').substringBefore(',').split(' ').filterNot { it.isEmpty() || it.equals("PLANT", ignoreCase = true) }.joinToString(" ")
        .takeIf(String::isNotEmpty)
        ?.let { named(it, placeSpelling) }

private fun named(name: String, spelling: Map<String, String>): String =
    if (name != name.uppercase()) name else name.split(' ').joinToString(" ") { word -> word.split('-').joinToString("-") { spelling[it] ?: capitalized(it) } }

private fun capitalized(part: String): String = part.lowercase().replaceFirstChar(Char::uppercase)
