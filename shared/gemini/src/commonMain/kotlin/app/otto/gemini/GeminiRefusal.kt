package app.otto.gemini

import app.otto.voice.DailyLimitReached
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

object GeminiRefusal {
    private const val TOO_MANY_REQUESTS = 429
    private const val DAILY_LIMIT = "daily_turn_limit"

    fun of(what: String, status: Int, body: String?): Exception =
        if (status == TOO_MANY_REQUESTS && body != null && namesTheDailyLimit(body)) {
            DailyLimitReached()
        } else {
            GeminiFailed("$what refused: ${GeminiFailed.category(status.toString())}")
        }

    private fun namesTheDailyLimit(body: String): Boolean = try {
        (Json.parseToJsonElement(body) as? JsonObject)?.containsKey(DAILY_LIMIT) == true
    } catch (notJson: SerializationException) {
        false
    }
}
