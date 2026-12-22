package app.otto.model

private const val VIN_LENGTH = 17
private const val CHECK_DIGIT_AT = 8
private const val SERIAL_DIGITS = 4
private val weights = listOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)
private val letterValues = (("ABCDEFGH" zipTo 1) + ("JKLMN" zipTo 1) + ("P" zipTo 7) + ("R" zipTo 9) + ("STUVWXYZ" zipTo 2)).toMap()
private val label = Regex("^(VIN|V\\.I\\.N\\.)( ?(NO|NUMBER)\\.?)?[ :#]+")

fun printedVin(lines: List<String>): Vin? {
    val found = lines.flatMap(::spellings).distinct().mapNotNull(::asPrinted)
    val checked = found.filter(Vin::checkDigitFits).distinct()
    return if (checked.isEmpty()) found.distinct().singleOrNull() else checked.singleOrNull()
}

private fun spellings(line: String): List<String> {
    val text = line.trim().uppercase().replace(label, "")
    return (text.split(' ') + text).map { it.filter(Char::isLetterOrDigit) }.map(::withoutImportMark).filter { it.length == VIN_LENGTH }
}

private fun withoutImportMark(text: String): String = if (text.length == VIN_LENGTH + 1) text.removePrefix("I") else text

private fun asPrinted(text: String): Vin? {
    if (text.none(Char::isDigit)) return null
    return Vin.parse(text.replace('I', '1').replace('O', '0').replace('Q', '0'))?.takeIf { it.value.takeLast(SERIAL_DIGITS).all(Char::isDigit) }
}

private fun Vin.checkDigitFits(): Boolean {
    val remainder = value.toList().zip(weights).sumOf { (char, weight) -> (char.digitToIntOrNull() ?: letterValues.getValue(char)) * weight } % 11
    return value[CHECK_DIGIT_AT] == if (remainder == 10) 'X' else remainder.digitToChar()
}

private infix fun String.zipTo(first: Int): List<Pair<Char, Int>> = mapIndexed { at, letter -> letter to first + at }
