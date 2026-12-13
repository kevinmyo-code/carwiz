package app.otto.voice

sealed interface ToolOutcome {
    val result: String

    data class Told(override val result: String) : ToolOutcome

    data class Spoken(val line: String) : ToolOutcome {
        override val result: String get() = SPOKEN_RESULT
    }

    companion object {
        const val SPOKEN_RESULT = "(no result: the tool failed, and the user was told so)"
    }
}
