package app.otto.voice

internal object CodeMention {
    private const val CODE_LENGTH = 5
    private const val SYSTEMS = "pbcu"
    private const val PLURAL = 's'
    private val word = Regex("[a-z0-9]+")
    private val pause = Regex("[.,;:!?]")
    private val code = Regex("[pbcu][0-9a-f]{4}")
    private val ones = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")
    private val teens = listOf("ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
    private val tens = listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
    private val spokenDigits: Map<String, String> =
        ones.withIndex().associate { (digit, name) -> name to "$digit" } + mapOf("oh" to "0", "o" to "0") +
            teens.withIndex().associate { (at, name) -> name to "${10 + at}" }

    fun named(text: String, car: CarSnapshot): List<CarCode> {
        val codes = car.codesRead
        if (codes.isEmpty()) return emptyList()
        val said = spelled(text)
        return said.mapNotNull { named -> codes.firstOrNull { it.code.equals(named, ignoreCase = true) } }.distinct()
    }

    fun codesIn(text: String): List<String> = spelled(text).map { it.uppercase() }.distinct()

    fun says(text: String, code: String): Boolean = spelled(text).any { it.equals(code, ignoreCase = true) }

    private fun spelled(text: String): List<String> = text.lowercase().split(pause).flatMap { clause ->
        val parts = digits(word.findAll(clause).map { it.value }.toList())
        parts.indices.mapNotNull { start -> joinedFrom(parts, start) }
    }

    private fun digits(words: List<String>): List<String> {
        val parts = mutableListOf<String>()
        var at = 0
        while (at < words.size) {
            val ten = tens.indexOf(words[at])
            val unit = words.getOrNull(at + 1)?.let(ones::indexOf)?.takeIf { it > 0 }
            when {
                ten >= 0 && unit != null -> parts += "${ten + 2}$unit".also { at++ }
                ten >= 0 -> parts += "${ten + 2}0"
                else -> parts += spokenDigits[words[at]] ?: words[at]
            }
            at++
        }
        return parts
    }

    private fun joinedFrom(parts: List<String>, start: Int): String? {
        if (parts[start].first() !in SYSTEMS) return null
        val joined = StringBuilder()
        var next = start
        while (joined.length < CODE_LENGTH && next < parts.size) joined.append(parts[next++])
        val plural = joined.length == CODE_LENGTH + 1 && parts[next - 1].let { it.length > 1 && it.last() == PLURAL && it[it.length - 2].isDigit() }
        val named = if (plural) joined.dropLast(1) else joined
        return named.toString().takeIf { code.matches(it) }
    }

    private val CarSnapshot.codesRead: List<CarCode>
        get() = when (this) {
            is CarSnapshot.Scanned -> codes.orEmpty()
            is CarSnapshot.Guest -> guest.scan?.codes.orEmpty()
            CarSnapshot.NoCar, is CarSnapshot.NotScanned -> emptyList()
        }
}
