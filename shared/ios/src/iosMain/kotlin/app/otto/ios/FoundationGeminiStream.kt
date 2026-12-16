package app.otto.ios

import app.otto.backend.BearerHeader
import app.otto.backend.InstallToken
import app.otto.gemini.GeminiRefusal
import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiStream
import app.otto.gemini.GeminiTurn
import app.otto.gemini.SseEvents
import app.otto.gemini.TokenUsage
import app.otto.voice.VoiceLog
import kotlin.concurrent.Volatile
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject

internal class FoundationGeminiStream(
    private val http: FoundationHttp,
    private val route: GeminiRoute,
    private val install: InstallToken,
    private val log: VoiceLog,
) : GeminiStream {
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
        val token = install.value()
        val answer = http.send(HttpRequest(url, "POST", headers(null, token) + (CONTENT_TYPE to JSON), GeminiRoute.turnCountBody(asked.id)))
        log.write("turn_count status=${answer.status}")
        if (answer.status == BearerHeader.REFUSED) install.forgetRefused(token)
        if (answer.status !in OK) throw GeminiRefusal.of("turn count", answer.status, answer.body)
        counted = asked.id
    }

    override suspend fun warmUp(): Int = http.send(HttpRequest(route.warmUpUrl, "HEAD", headers(null, install.value()))).status

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val sent = TimeSource.Monotonic.markNow()
        val asked = turn
        val token = install.value()
        val request = HttpRequest(route.streamUrl(model), "POST", headers(asked, token) + (CONTENT_TYPE to JSON), body.toString())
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
            if (refused.status == BearerHeader.REFUSED) install.forgetRefused(token)
            throw GeminiRefusal.of(model, refused.status, refused.body)
        } finally {
            log.write("gemini_call model=$model status=$status total_ms=${sent.elapsedNow().inWholeMilliseconds} ${TokenUsage.fields(usage)}")
        }
    }

    private fun headers(turn: GeminiTurn?, token: String): Map<String, String> = route.headers(turn) + BearerHeader.header(token)

    private companion object {
        const val CONTENT_TYPE = "Content-Type"
        const val JSON = "application/json"
        val OK = 200..299
    }
}
