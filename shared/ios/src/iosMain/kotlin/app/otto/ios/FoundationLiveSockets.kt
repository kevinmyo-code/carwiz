package app.otto.ios

import app.otto.backend.BearerHeader
import app.otto.backend.TokenStore
import app.otto.gemini.GeminiRefusal
import app.otto.gemini.GeminiRoute
import app.otto.gemini.LiveListener
import app.otto.gemini.LiveSocket
import app.otto.gemini.LiveSockets
import app.otto.voice.VoiceLog

internal class FoundationLiveSockets(private val http: FoundationHttp, private val log: VoiceLog) {
    fun viaRelay(route: GeminiRoute.ViaBackend, tokens: TokenStore): LiveSockets = LiveSockets { listener ->
        val bearer = tokens.read()?.let { mapOf(BearerHeader.header(it)) }.orEmpty()
        // CONSTRAINT: URLSession gives no body for a refused WebSocket handshake. The relay's sole socket 429 is the daily limit, so the status alone names it.
        open(HttpRequest(route.liveUrl, "GET", route.headers(null) + bearer), GeminiRefusal::ofRelaySocket, listener)
    }

    fun direct(url: String, listener: LiveListener): LiveSocket =
        open(HttpRequest(url, "GET", emptyMap()), { status -> GeminiRefusal.of(GeminiRefusal.SPEECH_TO_TEXT, status, null) }, listener)

    private fun open(request: HttpRequest, refusal: (Int) -> Exception, listener: LiveListener): LiveSocket =
        FoundationLiveSocket(http.webSocket(request), listener, refusal, log).also { it.start() }
}
