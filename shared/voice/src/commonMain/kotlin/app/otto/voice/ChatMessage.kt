package app.otto.voice

enum class ChatRole(val wire: String) {
    User("user"),
    Assistant("assistant"),
}

sealed interface ChatBlock {
    data class Words(val text: String) : ChatBlock

    data class Picture(val photo: Photo) : ChatBlock

    data class ToolUse(val id: String, val call: ModelEvent.ToolCall) : ChatBlock

    data class ToolResult(val id: String, val result: String, val note: String?) : ChatBlock

    data object CachePoint : ChatBlock
}

data class ChatMessage(val role: ChatRole, val blocks: List<ChatBlock>)
