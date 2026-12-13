package app.otto.voice

enum class ModelFinish(val wire: String) {
    Unstated("none"),
    Stop("stop"),
    MaxTokens("max_tokens"),
    MalformedToolCall("malformed_tool_call"),
    Blocked("blocked"),
    Other("other"),
}
