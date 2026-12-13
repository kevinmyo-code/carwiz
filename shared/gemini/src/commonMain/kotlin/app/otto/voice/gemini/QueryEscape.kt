package app.otto.voice.gemini

internal object QueryEscape {
    private const val KEPT = "-._*"
    private const val HEX = "0123456789ABCDEF"
    private const val NIBBLE = 4
    private const val LOW = 0xF

    fun of(value: String): String = buildString {
        for (byte in value.encodeToByteArray()) {
            val char = byte.toInt().toChar()
            when {
                byte >= 0 && (char.isLetterOrDigit() || char in KEPT) -> append(char)
                char == ' ' && byte >= 0 -> append('+')
                else -> {
                    val unsigned = byte.toInt() and 0xFF
                    append('%').append(HEX[unsigned shr NIBBLE]).append(HEX[unsigned and LOW])
                }
            }
        }
    }
}
