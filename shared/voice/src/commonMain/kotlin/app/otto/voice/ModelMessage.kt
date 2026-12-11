package app.otto.voice

sealed interface ModelMessage {
    data class UserSaid(val text: String) : ModelMessage

    data class OttoSaid(val text: String) : ModelMessage

    data class ToolCalled(val call: ModelEvent.ToolCall) : ModelMessage

    data class ToolAnswered(val tool: String, val result: String) : ModelMessage
}
