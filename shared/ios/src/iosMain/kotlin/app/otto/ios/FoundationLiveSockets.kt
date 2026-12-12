package app.otto.ios

import app.otto.voice.VoiceLog
import app.otto.voice.gemini.GeminiRoute
import app.otto.voice.gemini.LiveListener
import app.otto.voice.gemini.LiveSocket
import app.otto.voice.gemini.LiveSockets

internal class FoundationLiveSockets(
    private val http: FoundationHttp,
    private val route: GeminiRoute,
    private val install: InstallToken,
    private val log: VoiceLog,
) : LiveSockets {
    override fun open(listener: LiveListener): LiveSocket {
        val bearer = install.saved()?.let { mapOf("Authorization" to "Bearer $it") }.orEmpty()
        val task = http.webSocket(HttpRequest(route.liveUrl, "GET", route.headers(null) + bearer))
        return FoundationLiveSocket(task, listener, log).also { it.start() }
    }
}
