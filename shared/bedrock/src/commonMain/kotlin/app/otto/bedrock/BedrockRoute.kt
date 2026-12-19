package app.otto.bedrock

object BedrockRoute {
    fun host(region: String) = "https://bedrock-runtime.$region.amazonaws.com/"

    fun converseStreamUrl(region: String) = "${converseUrl(region)}-stream"

    fun converseUrl(region: String) = "${host(region)}model/${ConverseRequest.MODEL}/converse"

    fun headers(key: BedrockKey): Map<String, String> = mapOf(
        "Authorization" to "Bearer ${key.key}",
        "Content-Type" to "application/json",
    )
}
