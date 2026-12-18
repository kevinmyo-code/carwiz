package app.otto.gemini

import app.otto.voice.VoiceLog
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString

class OkHttpLiveSockets(private val client: OkHttpClient, private val log: VoiceLog) {
    fun along(route: GeminiRoute): LiveSockets = LiveSockets { listener -> open(route.liveUrl, listener) }

    fun open(url: String, listener: LiveListener): LiveSocket {
        val socket = client.newWebSocket(Request.Builder().url(url).build(), Relay(listener, log))
        return object : LiveSocket {
            override fun send(text: String) = socket.send(text)

            override fun close() {
                socket.close(NORMAL_CLOSE, null)
            }
        }
    }

    private class Relay(private val listener: LiveListener, private val log: VoiceLog) : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) =
            log.write("live_open handshake_ms=${response.receivedResponseAtMillis - response.sentRequestAtMillis}")

        override fun onMessage(webSocket: WebSocket, text: String) = listener.heard(text)

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = listener.heard(bytes.utf8())

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL_CLOSE, null)
            listener.closed(code)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            val refusal = response?.takeIf { it.code >= HTTP_ERRORS }
            if (refusal == null) {
                listener.closed(response?.code ?: LiveTranscribeWire.NO_ANSWER)
            } else {
                listener.refused(GeminiRefusal.of(GeminiRefusal.SPEECH_TO_TEXT, refusal.code, refusal.peekBody(GeminiRefusal.BODY_BYTES).string()))
            }
        }
    }

    private companion object {
        const val NORMAL_CLOSE = 1000
        const val HTTP_ERRORS = 400
    }
}
