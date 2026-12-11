package app.otto.voice

sealed interface ModelEvent {
    data class Text(val delta: String) : ModelEvent

    data class ToolCall(val name: String, val arguments: Map<String, String>) : ModelEvent
}
