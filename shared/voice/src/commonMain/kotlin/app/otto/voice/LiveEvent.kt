package app.otto.voice

sealed interface LiveEvent {
    class Audio(val audio: ReplyAudio) : LiveEvent

    data class UserWords(val text: String) : LiveEvent

    data class OttoWords(val text: String) : LiveEvent

    data class ToolCall(val id: String, val name: String, val arguments: Map<String, String>) : LiveEvent

    data object Interrupted : LiveEvent

    data object TurnDone : LiveEvent

    data class Usage(val input: Int, val cached: Int, val output: Int) : LiveEvent
}
