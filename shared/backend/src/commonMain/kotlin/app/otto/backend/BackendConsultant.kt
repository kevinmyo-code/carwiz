package app.otto.backend

import app.otto.voice.CONSULT_TIMEOUT_MS
import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant
import app.otto.voice.TalkLine
import app.otto.voice.WebPage
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class BackendConsultant(private val http: Http, backend: String) : Consultant {
    private val consults = "${backend.trimEnd('/')}/consults"

    override suspend fun consult(request: ConsultRequest): ConsultReply {
        val answer = http.send(HttpRequest(HttpMethod.Post, consults, json = body(request).toString(), readTimeout = CONSULT_TIMEOUT_MS.milliseconds))
        return reply(answer.status, answer.body)
    }

    private fun body(request: ConsultRequest): JsonObject = buildJsonObject {
        put("why", request.why.wire)
        put("question", request.question)
        put("car", request.car)
        put("codes", buildJsonArray { request.codes.forEach { add(JsonPrimitive(it)) } })
        put("facts", request.facts)
        if (request.talk.isNotEmpty()) put("talk", buildJsonArray { request.talk.forEach { add(line(it)) } })
    }

    private fun line(line: TalkLine): JsonObject = buildJsonObject {
        put("who", line.who.wire)
        put("said", line.said)
    }

    private fun reply(code: Int, body: String): ConsultReply = when (code) {
        in ANSWERED -> answer(code, body)
        DAILY_CAP -> ConsultReply.DailyCapReached
        STILL_RUNNING -> ConsultReply.StillRunning
        else -> ConsultReply.Failed("the backend answered $code")
    }

    private fun answer(code: Int, body: String): ConsultReply {
        val reply = try {
            Json.parseToJsonElement(body).jsonObject
        } catch (unreadable: SerializationException) {
            return ConsultReply.Failed("the backend answered $code with unreadable JSON: ${unreadable.message}")
        } catch (notAnObject: IllegalArgumentException) {
            return ConsultReply.Failed("the backend answered $code with JSON that is not an object")
        }
        val answer = reply["answer"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return ConsultReply.Failed("the backend answered $code with no answer")
        return ConsultReply.Answered(answer, reused = reply["reused"]?.jsonPrimitive?.booleanOrNull == true, pages(reply["sources"]))
    }

    private fun pages(sources: JsonElement?): List<WebPage> = (sources as? JsonArray).orEmpty()
        .mapNotNull { source -> (source as? JsonObject)?.let { WebPage.of(text(it["title"]), text(it["url"])) } }
        .distinctBy(WebPage::url)
        .take(MOST_PAGES)

    private fun text(value: JsonElement?): String? = (value as? JsonPrimitive)?.contentOrNull

    private companion object {
        val ANSWERED = setOf(200, 201)
        const val MOST_PAGES = 3
        const val DAILY_CAP = 429
        const val STILL_RUNNING = 409
    }
}
