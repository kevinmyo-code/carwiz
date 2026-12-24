package app.otto.voice

enum class AccountStop(val service: String, val reason: String) {
    CartesiaCredits(service = "cartesia", reason = "credits"),
    BedrockCredits(service = "bedrock", reason = "credits"),
    BedrockQuota(service = "bedrock", reason = "quota"),
    BedrockAccess(service = "bedrock", reason = "access"),
    AnthropicCredits(service = "anthropic", reason = "credits"),
    AppUnconfirmed(service = "otto", reason = "app_check"),
}
