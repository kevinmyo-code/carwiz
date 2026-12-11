package app.otto.voice

const val WARM_UP_TIMEOUT_MS = 10_000L
const val MODEL_FIRST_TOKEN_TIMEOUT_MS = 8_000L

enum class VendorWait(val wire: String, val limitMs: Long) {
    WarmUp("warm_up", WARM_UP_TIMEOUT_MS),
    ModelFirstToken("model_first_token", MODEL_FIRST_TOKEN_TIMEOUT_MS),
}
