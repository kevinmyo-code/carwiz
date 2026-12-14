package app.otto.voice

enum class Tone(val word: String, val use: String) {
    Advisor("advisor", "the default, for plain answers, setup, and small talk"),
    Concerned("concerned", "for a warning light, a trouble code, or a fault"),
    ;

    companion object {
        fun of(word: String): Tone = entries.firstOrNull { it.word == word.trim().lowercase() } ?: Advisor
    }
}
