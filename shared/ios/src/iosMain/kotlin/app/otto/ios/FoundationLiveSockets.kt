package app.otto.ios

import app.otto.gemini.GeminiRoute
import app.otto.gemini.LiveListener
import app.otto.gemini.LiveSocket
import app.otto.gemini.LiveSockets
import app.otto.voice.VoiceLog

internal class FoundationLiveSockets(
    private val http: FoundationHttp,
    private val route: GeminiRoute.ViaBackend,
    private val install: InstallToken,
    private val log: VoiceLog,
) : LiveSockets {
    override fun open(listener: LiveListener): LiveSocket {
        val bearer = install.saved()?.let { mapOf("Authorization" to "Bearer $it") }.orEmpty()
        val task = http.webSocket(HttpRequest(route.liveUrl, "GET", route.headers(null) + bearer))
        return FoundationLiveSocket(task, listener, log).also { it.start() }
    }
}
