package app.otto.anthropic

fun interface AnthropicTokens {
    suspend fun current(): String?
}
