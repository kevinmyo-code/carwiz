package app.otto.voice

enum class RoundWords {
    None,
    Said,
    Asked,
    ;

    companion object {
        fun of(text: String): RoundWords = when {
            text.isBlank() -> None
            SpokenGreetings.asks(text) -> Asked
            else -> Said
        }
    }
}
