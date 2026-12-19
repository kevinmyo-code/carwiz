package app.otto.ios

import app.otto.gemini.GeminiFailed
import app.otto.gemini.LiveListener
import app.otto.gemini.LiveSocket
import app.otto.gemini.LiveTranscribeWire
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURLSessionWebSocketCloseCodeInvalid
import platform.Foundation.NSURLSessionWebSocketCloseCodeNormalClosure
import platform.Foundation.NSURLSessionWebSocketMessage
import platform.Foundation.NSURLSessionWebSocketTask

internal class FoundationLiveSocket(private val task: NSURLSessionWebSocketTask, private val listener: LiveListener, private val log: VoiceLog) : LiveSocket {
    private val lock = SynchronizedObject()
    private var over = false

    fun start() {
        task.resume()
        receive()
    }

    override fun send(text: String): Boolean {
        if (synchronized(lock) { over }) return false
        task.sendMessage(NSURLSessionWebSocketMessage(string = text)) { error ->
            error?.let { log.write("live_send failed: ${it.localizedDescription}") }
        }
        return true
    }

    override fun close() {
        if (end()) task.cancelWithCloseCode(NSURLSessionWebSocketCloseCodeNormalClosure, null)
    }

    private fun receive() {
        task.receiveMessageWithCompletionHandler { message, error ->
            if (error != null) {
                if (end()) ended()
            } else {
                (message?.string ?: message?.data?.toByteArray()?.decodeToString())?.let(listener::heard)
                receive()
            }
        }
    }

    private fun end(): Boolean = synchronized(lock) {
        val first = !over
        over = true
        first
    }

    private fun ended() {
        val status = (task.response as? NSHTTPURLResponse)?.statusCode?.toInt()
        when {
            // CONSTRAINT: URLSession gives no body for a refused WebSocket handshake, so the refusal carries only its status.
            status != null && status >= HTTP_ERRORS -> listener.refused(GeminiFailed("speech to speech refused: ${GeminiFailed.category(status.toString())}", status))
            task.closeCode != NSURLSessionWebSocketCloseCodeInvalid -> listener.closed(task.closeCode.toInt())
            else -> listener.closed(LiveTranscribeWire.NO_ANSWER)
        }
    }

    companion object {
        private const val HTTP_ERRORS = 400

        fun open(http: FoundationHttp, url: String, listener: LiveListener, log: VoiceLog): LiveSocket =
            FoundationLiveSocket(http.webSocket(HttpRequest(url, "GET", emptyMap())), listener, log).also { it.start() }
    }
}
