package app.otto.voice

sealed interface ToolAnswer {
    val told: String

    data class Told(override val told: String) : ToolAnswer

    data class Saved(override val told: String, val save: CleanSave) : ToolAnswer
}

internal fun ToolAnswer.noted(note: String?): ToolAnswer = if (note == null) {
    this
} else {
    when (this) {
        is ToolAnswer.Told -> copy(told = "$told $note")
        is ToolAnswer.Saved -> copy(told = "$told $note")
    }
}
