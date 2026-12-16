package app.otto.ios

import app.otto.backend.BearerHeader
import app.otto.backend.TokenStore
import app.otto.gemini.GeminiRoute
import app.otto.gemini.LiveListener
import app.otto.gemini.LiveSocket
import app.otto.gemini.LiveSockets
import app.otto.voice.VoiceLog

internal class FoundationLiveSockets(
    private val http: FoundationHttp,
    private val route: GeminiRoute.ViaBackend,
    private val tokens: TokenStore,
    private val log: VoiceLog,
) : LiveSockets {
    override fun open(listener: LiveListener): LiveSocket {
        val bearer = tokens.read()?.let { mapOf(BearerHeader.header(it)) }.orEmpty()
        val task = http.webSocket(HttpRequest(route.liveUrl, "GET", route.headers(null) + bearer))
        return FoundationLiveSocket(task, listener, log).also { it.start() }
    }
}
