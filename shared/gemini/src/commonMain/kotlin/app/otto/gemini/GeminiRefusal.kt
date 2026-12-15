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
    private const val ALERT_LIMIT = "daily_alert_turn_limit"
    private const val DISTIL_LIMIT = "daily_distil_limit"

    fun of(what: String, status: Int, body: String?): Exception = when {
        status == TOO_MANY_REQUESTS && body != null && names(body, DAILY_LIMIT) -> DailyLimitReached()
        status == TOO_MANY_REQUESTS && body != null && names(body, ALERT_LIMIT) -> GeminiFailed("$what refused: alert_turn_limit", status)
        status == TOO_MANY_REQUESTS && body != null && names(body, DISTIL_LIMIT) -> DistilLimitReached()
        else -> GeminiFailed("$what refused: ${GeminiFailed.category(status.toString())}", status)
    }

    fun ofRelaySocket(status: Int): Exception =
        if (status == TOO_MANY_REQUESTS) DailyLimitReached() else of(SPEECH_TO_TEXT, status, null)

    private fun names(body: String, limit: String): Boolean = try {
        (Json.parseToJsonElement(body) as? JsonObject)?.containsKey(limit) == true
    } catch (notJson: SerializationException) {
        false
    }
}
