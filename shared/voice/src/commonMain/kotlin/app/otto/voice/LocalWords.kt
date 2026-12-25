package app.otto.voice

object LocalWords {
    fun guide(voice: OttoVoice): String? = when (voice) {
        OttoVoice.Standard -> null
        OttoVoice.Singaporean -> SINGAPORE
    }

    private val STANDARD_WORDS = mapOf(
        "tyre" to "tire", "tyres" to "tires", "windscreen" to "windshield", "bonnet" to "hood", "boot" to "trunk", "petrol" to "fuel",
    )

    fun standard(word: String): String = STANDARD_WORDS[word] ?: word

    fun spellings(standard: String): List<String> = listOf(standard) + STANDARD_WORDS.filterValues { it == standard }.keys

    private const val SINGAPORE =
        "Use Singapore's words for cars: petrol for gas or gasoline, bonnet for hood, boot for trunk, tyre for tire, windscreen " +
            "for windshield, and workshop for shop. Give fluid amounts in litres. Keep the words that name something else, such as " +
            "exhaust gas and head gasket. Speak clear standard English, as in a formal speech in Singapore, and stay as warm and lively as ever. " +
            "Never use Singlish, and never say lah, leh, lor or wait ah, even when the user does."
}
