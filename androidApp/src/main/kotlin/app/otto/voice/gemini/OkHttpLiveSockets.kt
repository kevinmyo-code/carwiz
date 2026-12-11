package app.otto.voice.gemini

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString

class OkHttpLiveSockets(
    private val client: OkHttpClient,
    private val key: String,
    private val address: String = LiveTranscribeWire.ADDRESS,
) : LiveSockets {
    override fun open(listener: LiveListener): LiveSocket {
        val socket = client.newWebSocket(Request.Builder().url(LiveTranscribeWire.url(key, address)).build(), Relay(listener))
        return object : LiveSocket {
            override fun send(text: String) = socket.send(text)

            override fun close() {
                socket.close(NORMAL_CLOSE, null)
            }
        }
    }

    private class Relay(private val listener: LiveListener) : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, text: String) = listener.heard(text)

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = listener.heard(bytes.utf8())

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL_CLOSE, null)
            listener.closed(code)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = listener.closed(response?.code ?: NO_ANSWER)
    }

    private companion object {
        const val NORMAL_CLOSE = 1000
        const val NO_ANSWER = -1
    }
}
