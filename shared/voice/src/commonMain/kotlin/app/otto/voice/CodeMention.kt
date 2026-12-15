package app.otto.voice

internal object CodeMention {
    private const val CODE_LENGTH = 5
    private const val SYSTEMS = "pbcu"
    private val word = Regex("[a-z0-9]+")
    private val code = Regex("[pbcu][0-9a-f]{4}")
    private val spokenDigits = mapOf(
        "zero" to "0", "oh" to "0", "one" to "1", "two" to "2", "three" to "3", "four" to "4",
        "five" to "5", "six" to "6", "seven" to "7", "eight" to "8", "nine" to "9",
    )

    fun named(text: String, car: CarSnapshot): List<CarCode> {
        val codes = car.codesRead
        if (codes.isEmpty()) return emptyList()
        val said = spelled(text)
        return said.mapNotNull { named -> codes.firstOrNull { it.code.equals(named, ignoreCase = true) } }.distinct()
    }

    private fun spelled(text: String): List<String> {
        val parts = word.findAll(text.lowercase()).map { spokenDigits[it.value] ?: it.value }.toList()
        return parts.indices.mapNotNull { start -> joinedFrom(parts, start) }
    }

    private fun joinedFrom(parts: List<String>, start: Int): String? {
        if (parts[start].first() !in SYSTEMS) return null
        val joined = StringBuilder()
        var next = start
        while (joined.length < CODE_LENGTH && next < parts.size) joined.append(parts[next++])
        return joined.toString().takeIf { code.matches(it) }
    }

    private val CarSnapshot.codesRead: List<CarCode>
        get() = when (this) {
            is CarSnapshot.Scanned -> codes.orEmpty()
            is CarSnapshot.Guest -> guest.scan?.codes.orEmpty()
            CarSnapshot.NoCar, is CarSnapshot.NotScanned -> emptyList()
        }
}
