package app.otto.ios

import app.otto.cartesia.CartesiaSocket
import app.otto.cartesia.CartesiaSockets
import app.otto.cartesia.SocketListener
import app.otto.voice.VoiceLog

internal class FoundationCartesiaSockets(private val http: FoundationHttp, private val what: String, private val log: VoiceLog) : CartesiaSockets {
    override fun open(url: String, listener: SocketListener): CartesiaSocket {
        val task = http.webSocket(HttpRequest(url, "GET", emptyMap()))
        return FoundationCartesiaSocket(task, listener, what, log).also { it.start() }
    }
}
