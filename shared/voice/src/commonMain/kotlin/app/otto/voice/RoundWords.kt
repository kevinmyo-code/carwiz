package app.otto.voice

enum class RoundWords {
    None,
    Said,
    ;

    companion object {
        fun of(text: String): RoundWords = if (text.isBlank()) None else Said
    }
}
