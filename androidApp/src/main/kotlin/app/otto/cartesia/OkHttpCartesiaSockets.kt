package app.otto.cartesia

import app.otto.voice.VoiceLog
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString

class OkHttpCartesiaSockets(private val client: OkHttpClient, private val what: String, private val log: VoiceLog) : CartesiaSockets {
    override fun open(url: String, listener: SocketListener): CartesiaSocket {
        val socket = client.newWebSocket(Request.Builder().url(url).build(), Relay(listener, what, log))
        return object : CartesiaSocket {
            override fun sendText(text: String) = socket.send(text)

            override fun sendBytes(bytes: ByteArray) = socket.send(bytes.toByteString())

            override fun close() {
                socket.close(NORMAL_CLOSE, null)
            }
        }
    }

    private class Relay(private val listener: SocketListener, private val what: String, private val log: VoiceLog) : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            log.write("cartesia_open what=${what.replace(' ', '_')} handshake_ms=${response.receivedResponseAtMillis - response.sentRequestAtMillis}")
            listener.opened()
        }

        override fun onMessage(webSocket: WebSocket, text: String) = listener.heard(text)

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = listener.heard(bytes.utf8())

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL_CLOSE, null)
            listener.closed(code)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            val refusal = response?.takeIf { it.code >= HTTP_ERRORS }
            if (refusal == null) {
                listener.closed(response?.code ?: CartesiaFailed.NO_ANSWER)
            } else {
                listener.failed(CartesiaFailed.refused(what, refusal.code, refusal.peekBody(CartesiaFailed.BODY_CHARS.toLong()).string()))
            }
        }
    }

    private companion object {
        const val NORMAL_CLOSE = 1000
        const val HTTP_ERRORS = 400
    }
}
