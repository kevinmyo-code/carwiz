package app.otto.bedrock

internal object EventHeaders {
    private const val BYTES = 6
    private const val STRING = 7
    private const val LENGTH_BYTES = 2

    private val FIXED_SIZES = mapOf(0 to 0, 1 to 0, 2 to 1, 3 to 2, 4 to 4, 5 to 8, 8 to 8, 9 to 16)

    fun read(bytes: ByteArray, from: Int, until: Int): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        var at = from
        while (at < until) {
            val nameLength = bytes[at].toInt() and 0xFF
            val typeAt = at + 1 + nameLength
            within(typeAt + 1, until)
            val name = bytes.decodeToString(at + 1, typeAt)
            val type = bytes[typeAt].toInt()
            at = typeAt + 1
            at += when (type) {
                BYTES, STRING -> {
                    within(at + LENGTH_BYTES, until)
                    val length = bytes.short(at)
                    within(at + LENGTH_BYTES + length, until)
                    if (type == STRING) headers[name] = bytes.decodeToString(at + LENGTH_BYTES, at + LENGTH_BYTES + length)
                    LENGTH_BYTES + length
                }
                else -> FIXED_SIZES[type] ?: throw BedrockFailed("event stream header $name has unknown type $type")
            }
            within(at, until)
        }
        return headers
    }

    private fun within(at: Int, until: Int) {
        if (at > until) throw BedrockFailed("event stream headers overrun their length")
    }
}
