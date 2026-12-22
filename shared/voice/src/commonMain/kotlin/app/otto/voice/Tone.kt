package app.otto.voice

enum class Tone(val word: String, val use: String, val light: Boolean = false) {
    Advisor("advisor", "is the default, for plain answers and setup"),
    Concerned("concerned", "is for a warning light, a trouble code, or a fault"),
    Steady("steady", "is for safety advice, such as to pull over"),
    Relaxed("relaxed", "is for small talk, or good news with nothing wrong", light = true),
    Glad("glad", "is for when the user fixed something or tells you good news", light = true),
    Laughing("laughing", "plays a short laugh before your words, for when the user jokes or puts off something small", light = true),
    Guessing("guessing", "is for a guess, such as a rough price or how long a part lasts"),
    Sorry("sorry", "is for an apology, or a reply to a frustrated user"),
    Slower("slower", "is for saying something again"),
    ;

    val afterOpening: Tone get() = if (this == Laughing) Relaxed else this

    companion object {
        fun known(word: String): Tone? = entries.firstOrNull { it.word == word.trim().lowercase() }

        fun of(word: String): Tone = known(word) ?: Advisor
    }
}
