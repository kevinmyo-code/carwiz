package app.otto.model

private const val LETTERS_OF_A_WORD = 4
private val vinLabel = Regex("\\b(VIN\\b|V\\.I\\.N\\.)( ?(NO|NUMBER)\\b\\.?)?[ :#]*", RegexOption.IGNORE_CASE)

internal data class VinSplit(val vins: List<String>, val rest: String)

internal fun splitVins(line: String): VinSplit {
    val vins = line.split(' ').filter(::holdsVin)
    if (vins.isNotEmpty()) return VinSplit(vins, vins.fold(line) { rest, vin -> rest.replace(vin, "") }.replace(vinLabel, ""))
    val spelledOut = holdsVin(line) && (vinLabel.containsMatchIn(line) || line.split(' ').none(::isWord))
    return if (spelledOut) VinSplit(listOf(line), "") else VinSplit(emptyList(), line)
}

private fun holdsVin(text: String): Boolean = printedVin(listOf(text))?.value?.any(Char::isLetter) == true

private fun isWord(text: String): Boolean = text.length >= LETTERS_OF_A_WORD && text.all(Char::isLetter) && text.any { it.lowercaseChar() in "aeiou" }
