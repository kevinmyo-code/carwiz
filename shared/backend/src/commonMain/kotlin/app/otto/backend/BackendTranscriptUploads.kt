package app.otto.backend

import app.otto.voice.AnsweredTool
import app.otto.voice.BadCallWhy
import app.otto.voice.CallRating
import app.otto.voice.CallStartCar
import app.otto.voice.LoggedLine
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.TranscriptUploads
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendTranscriptUploads(
    private val http: Http,
    private val token: InstallToken,
    backend: String,
    private val appVersion: String,
    private val platform: Platform,
    private val uploadTimeout: Duration = UPLOAD_TIMEOUT,
) : TranscriptUploads {
    private val withInstall = BearerCalls(http, token)

    private val transcripts = "${backend.trimEnd('/')}/call_transcripts"

    override suspend fun upload(call: PastCall): ServerAnswer {
        val full = posted(body(call))
        return if (full is ServerAnswer.Refused) posted(withoutCar(call)) else full
    }

    override suspend fun rate(started: Instant, rating: CallRating.Told): ServerAnswer =
        sent(HttpMethod.Put, "$transcripts/${callId(started)}/rating", rated(rating), stored = setOf(RATED), refused = RATING_REFUSED)

    private suspend fun posted(body: JsonObject): ServerAnswer = sent(HttpMethod.Post, transcripts, body, STORED, REFUSED)

    private suspend fun sent(method: HttpMethod, url: String, body: JsonObject, stored: Set<Int>, refused: Set<Int>): ServerAnswer {
        val request = HttpRequest(method, url, json = body.toString(), answer = AnswerUse.StatusOnly)
        val bounded = suspend { withTimeoutOrNull(uploadTimeout) { withInstall.send(request) } ?: throw TransportException("no answer in $uploadTimeout", null) }
        return answered(bounded) { status ->
            when (status) {
                in stored -> ServerAnswer.Done
                in refused -> ServerAnswer.Refused("http_$status")
                else -> ServerAnswer.Failed("http_$status")
            }
        }
    }

    override suspend fun delete(started: Instant): ServerAnswer = deleting("$transcripts/${callId(started)}")

    override suspend fun deleteAll(): ServerAnswer = deleting(transcripts)

    private suspend fun deleting(url: String): ServerAnswer = when (val deleted = deleteWithStoredToken(http, token, url)) {
        StoredTokenDelete.Gone -> ServerAnswer.Done
        is StoredTokenDelete.Failed -> ServerAnswer.Failed(deleted.why)
    }

    private suspend fun answered(send: suspend () -> HttpAnswer, read: (Int) -> ServerAnswer): ServerAnswer {
        val answer = try {
            send()
        } catch (e: TransportException) {
            return ServerAnswer.Failed("network: ${e::class.simpleName}")
        }
        return read(answer.status)
    }

    private fun withoutCar(call: PastCall): JsonObject = buildJsonObject {
        put("call_id", callId(call.started))
        put("started_at", call.started.toString())
        put("length_ms", call.length.inWholeMilliseconds)
        put("app_version", call.appVersion ?: appVersion)
        put("platform", platform.wire)
        put("tools", buildJsonArray { call.tools.forEach { add(it) } })
        put("turns", buildJsonArray { call.lines.forEach { add(turn(it)) } })
        put("log", buildJsonArray { call.log.forEach { add(logged(it)) } })
    }

    private fun body(call: PastCall): JsonObject = JsonObject(withoutCar(call) + buildJsonObject {
        put("car", call.startCar?.let(::car) ?: JsonNull)
        put("tool_answers", buildJsonArray { call.toolAnswers.forEach { add(answered(it)) } })
    })

    private fun car(car: CallStartCar): JsonObject = buildJsonObject {
        put("year", car.year)
        put("make", car.make)
        put("model", car.model)
        put("engine_liters", car.engineLiters)
        put("fuel", car.fuel?.name)
        put("codes", car.codes?.let { codes -> buildJsonArray { codes.forEach { add(it) } } } ?: JsonNull)
    }

    private fun rated(rating: CallRating.Told): JsonObject = buildJsonObject {
        put("verdict", if (rating is CallRating.Bad) "bad" else "good")
        put("why", (rating as? CallRating.Bad)?.let { WHYS.getValue(it.why) })
    }

    private fun answered(answer: AnsweredTool): JsonObject = buildJsonObject {
        put("at_ms", answer.at.inWholeMilliseconds)
        put("tool", answer.tool)
        put("answer", answer.answer)
    }

    private fun logged(line: LoggedLine): JsonObject = buildJsonObject {
        put("at_ms", line.at.inWholeMilliseconds)
        put("line", line.line)
    }

    private fun turn(line: PastLine): JsonObject = buildJsonObject {
        put("who", if (line.who == Who.User) "user" else "otto")
        put("at_ms", line.at.inWholeMilliseconds)
        put("text", (line as? PastLine.Said)?.text.orEmpty())
        put("photo", line is PastLine.PhotoSent)
    }

    private fun callId(started: Instant): String = started.toEpochMilliseconds().toString()

    private companion object {
        val STORED = setOf(200, 201)
        val REFUSED = setOf(400, 413)
        const val RATED = 204
        val RATING_REFUSED = setOf(400, 410)
        val WHYS = mapOf(
            BadCallWhy.NotAsked to "not_asked",
            BadCallWhy.NotSaid to "not_said",
            BadCallWhy.Misheard to "misheard",
            BadCallWhy.WrongDiagnosis to "wrong_diagnosis",
            BadCallWhy.TooSlow to "too_slow",
            BadCallWhy.SomethingElse to "something_else",
        )
        val UPLOAD_TIMEOUT = 20.seconds
    }
}
