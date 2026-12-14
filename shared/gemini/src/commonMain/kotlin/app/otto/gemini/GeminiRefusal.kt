package app.otto.gemini

import app.otto.voice.DailyLimitReached
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

object GeminiRefusal {
    const val SPEECH_TO_TEXT = "speech to text"
    const val BODY_BYTES = 4_096L
    private const val TOO_MANY_REQUESTS = 429
    private const val DAILY_LIMIT = "daily_turn_limit"

    fun of(what: String, status: Int, body: String?): Exception =
        if (status == TOO_MANY_REQUESTS && body != null && namesTheDailyLimit(body)) {
            DailyLimitReached()
        } else {
            GeminiFailed("$what refused: ${GeminiFailed.category(status.toString())}", status)
        }

    fun ofRelaySocket(status: Int): Exception =
        if (status == TOO_MANY_REQUESTS) DailyLimitReached() else of(SPEECH_TO_TEXT, status, null)

    private fun namesTheDailyLimit(body: String): Boolean = try {
        (Json.parseToJsonElement(body) as? JsonObject)?.containsKey(DAILY_LIMIT) == true
    } catch (notJson: SerializationException) {
        false
    }
}
