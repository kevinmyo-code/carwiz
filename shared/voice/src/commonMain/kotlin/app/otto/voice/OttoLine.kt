package app.otto.voice

sealed interface OttoLine {
    val words: String

    data class Recorded(val clip: Clip) : OttoLine {
        override val words: String get() = clip.words
    }

    data class Spoken(override val words: String, val tone: Tone) : OttoLine
}
