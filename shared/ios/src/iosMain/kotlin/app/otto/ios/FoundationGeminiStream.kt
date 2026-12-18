package app.otto.ios

import app.otto.backend.BearerHeader
import app.otto.backend.InstallToken
import app.otto.gemini.GeminiRefusal
import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiStream
import app.otto.gemini.GeminiStreamRoute
import app.otto.gemini.GeminiTurn
import app.otto.gemini.VertexRoute
import app.otto.voice.SseEvents
import app.otto.gemini.TokenUsage
import app.otto.voice.VoiceLog
import kotlin.concurrent.Volatile
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject

internal class FoundationGeminiStream private constructor(
    private val http: FoundationHttp,
    private val log: VoiceLog,
    private val route: GeminiStreamRoute,
    private val install: InstallToken?,
) : GeminiStream {
    constructor(http: FoundationHttp, route: GeminiRoute.ViaBackend, install: InstallToken, log: VoiceLog) : this(http, log, route, install)

    constructor(http: FoundationHttp, route: VertexRoute, log: VoiceLog) : this(http, log, route, null)

    @Volatile
    private var turn: GeminiTurn? = null

    @Volatile
    private var counted: String? = null

    override fun startTurn(turn: GeminiTurn) {
        this.turn = turn
    }

    override suspend fun countTurn() {
        val url = route.turnCountUrl ?: return
        val asked = checkNotNull(turn) { "a turn was counted before one started" }
        if (asked.id == counted) return
        val token = install?.value()
        val answer = http.send(HttpRequest(url, "POST", bearer(token) + (CONTENT_TYPE to JSON), GeminiRoute.turnCountBody(asked.id)))
        log.write("turn_count status=${answer.status}")
        if (answer.status == BearerHeader.REFUSED) forgetRefused(token)
        if (answer.status !in OK) throw GeminiRefusal.of("turn count", answer.status, answer.body)
        counted = asked.id
    }

    override suspend fun warmUp(): Int = http.send(HttpRequest(route.warmUpUrl(), "HEAD", bearer(install?.value()))).status

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val sent = TimeSource.Monotonic.markNow()
        val asked = turn
        val token = install?.value()
        val target = route.call(model, asked)
        val request = HttpRequest(target.url, "POST", target.headers + bearer(token) + (CONTENT_TYPE to JSON), body.toString())
        var status = "ok"
        var usage: TokenUsage? = null
        try {
            http.lines(request).collect { line ->
                counted = asked?.id
                SseEvents.event(line)?.let {
                    usage = TokenUsage.of(it) ?: usage
                    emit(it)
                }
            }
        } catch (refused: HttpRefused) {
            status = refused.status.toString()
            if (refused.status == BearerHeader.REFUSED) forgetRefused(token)
            throw GeminiRefusal.of(model, refused.status, refused.body)
        } finally {
            log.write("gemini_call model=$model status=$status total_ms=${sent.elapsedNow().inWholeMilliseconds} ${TokenUsage.fields(usage)}")
        }
    }

    private fun bearer(token: String?): Map<String, String> = token?.let { mapOf(BearerHeader.header(it)) }.orEmpty()

    private suspend fun forgetRefused(token: String?) {
        token?.let { install?.forgetRefused(it) }
    }

    private companion object {
        const val CONTENT_TYPE = "Content-Type"
        const val JSON = "application/json"
        val OK = 200..299
    }
}
