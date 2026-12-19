package app.otto.backend

import app.otto.voice.AlertLedger
import app.otto.voice.AlertTally
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

class BackendAlertLedger(private val http: Http, backend: String) : AlertLedger {
    private val url = "${backend.trimEnd('/')}/usage/turns"

    override suspend fun counted(turn: String): AlertTally {
        val body = buildJsonObject {
            put("turn_id", turn)
            put("kind", ALERT)
        }
        val answer = http.send(HttpRequest(HttpMethod.Post, url, json = body.toString()))
        return when (answer.status) {
            in COUNTED -> tally(answer.body)
            SPENT -> AlertTally.Spent
            else -> throw BackendRefused("the backend answered ${answer.status} to an alert turn: ${answer.body.take(REFUSAL_CHARS)}")
        }
    }

    private fun tally(body: String): AlertTally.Counted {
        val usage = try {
            Json.parseToJsonElement(body).jsonObject
        } catch (unreadable: SerializationException) {
            throw BackendRefused("the backend counted an alert turn with an answer that is not JSON", unreadable)
        } catch (notAnObject: IllegalArgumentException) {
            throw BackendRefused("the backend counted an alert turn with an answer that is not a JSON object", notAnObject)
        }
        return AlertTally.Counted(usage.count(USED), usage.count(LIMIT))
    }

    private fun JsonObject.count(name: String): Int =
        (get(name) as? JsonPrimitive)?.intOrNull ?: throw BackendRefused("the backend counted an alert turn with no $name")

    private companion object {
        const val ALERT = "alert"
        const val USED = "alert_turns_today"
        const val LIMIT = "daily_alert_turn_limit"
        val COUNTED = setOf(200, 201)
        const val SPENT = 429
        const val REFUSAL_CHARS = 200
    }
}
