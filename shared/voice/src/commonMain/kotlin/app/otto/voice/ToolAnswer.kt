package app.otto.voice

sealed interface ToolAnswer {
    val told: String

    data class Told(override val told: String) : ToolAnswer

    data class Saved(override val told: String, val save: CleanSave) : ToolAnswer
}
