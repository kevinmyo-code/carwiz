package app.otto.voice

enum class Tone(val word: String, val use: String) {
    Advisor("advisor", "is the default, for plain answers and setup"),
    Concerned("concerned", "is for a warning light, a trouble code, or a fault"),
    Steady("steady", "is for safety advice, such as to pull over"),
    Relaxed("relaxed", "is for small talk, or good news with nothing wrong"),
    Sorry("sorry", "is for an apology, or a reply to a frustrated user"),
    Slower("slower", "is for saying something again"),
    ;

    companion object {
        fun known(word: String): Tone? = entries.firstOrNull { it.word == word.trim().lowercase() }

        fun of(word: String): Tone = known(word) ?: Advisor
    }
}
