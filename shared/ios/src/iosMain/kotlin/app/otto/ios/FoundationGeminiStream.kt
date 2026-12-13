package app.otto.ios

import app.otto.voice.VoiceLog
import app.otto.voice.gemini.GeminiFailed
import app.otto.voice.gemini.GeminiRoute
import app.otto.voice.gemini.GeminiStream
import app.otto.voice.gemini.SseEvents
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
    private var turn: String? = null

    override fun startTurn(turn: String) {
        this.turn = turn
    }

    override suspend fun warmUp() {
        http.send(HttpRequest(route.warmUpUrl, "HEAD", headers(null)))
    }

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val sent = TimeSource.Monotonic.markNow()
        val request = HttpRequest(route.streamUrl(model), "POST", headers(turn) + (CONTENT_TYPE to JSON), body.toString())
        var status = "ok"
        try {
            http.lines(request).collect { line -> SseEvents.event(line)?.let { emit(it) } }
        } catch (refused: HttpRefused) {
            status = refused.status.toString()
            if (refused.status == UNAUTHORIZED) install.forget()
            throw GeminiFailed("$model refused: ${GeminiFailed.category(status)}")
        } finally {
            log.write("gemini_call model=$model status=$status total_ms=${sent.elapsedNow().inWholeMilliseconds}")
        }
    }

    private suspend fun headers(turn: String?): Map<String, String> = route.headers(turn) + (AUTHORIZATION to "Bearer ${install.value()}")

    private companion object {
        const val AUTHORIZATION = "Authorization"
        const val CONTENT_TYPE = "Content-Type"
        const val JSON = "application/json"
        const val UNAUTHORIZED = 401
    }
}
