package app.otto.anthropic

object AnthropicRoute {
    const val HOST = "https://api.anthropic.com/"
    const val MESSAGES_URL = "${HOST}v1/messages"
    private const val API_VERSION = "2026-10-21"
    private const val UNCOMPRESSED = "identity"

    fun headers(token: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer $token",
        "anthropic-version" to API_VERSION,
        "Content-Type" to "application/json",
        "Accept-Encoding" to UNCOMPRESSED,
    )
}
