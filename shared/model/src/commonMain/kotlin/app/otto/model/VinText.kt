package app.otto.model

sealed interface VinText {
    data object Blank : VinText

    data class NotAVin(val characters: Int) : VinText

    data class Valid(val vin: Vin) : VinText

    companion object {
        const val VIN_LENGTH = 17
        private val separators = setOf(CharCategory.DASH_PUNCTUATION, CharCategory.FORMAT, CharCategory.CONTROL)

        fun read(text: String): VinText {
            val characters = text.filterNot { it.isWhitespace() || it == '.' || it == ',' || it.category in separators }.uppercase()
            if (characters.isEmpty()) return Blank
            return Vin.parse(characters)?.let(::Valid) ?: NotAVin(characters.length)
        }
    }
}
