package app.otto.bedrock

object BedrockRoute {
    fun host(region: String) = "https://bedrock-mantle.$region.api.aws/"

    fun chatUrl(region: String) = "${host(region)}openai/v1/chat/completions"

    fun headers(key: BedrockKey): Map<String, String> = mapOf(
        "Authorization" to "Bearer ${key.key}",
        "Content-Type" to "application/json",
        "Accept" to "text/event-stream",
    )
}
