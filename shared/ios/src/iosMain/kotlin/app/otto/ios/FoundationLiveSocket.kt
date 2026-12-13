package app.otto.ios

import app.otto.gemini.GeminiRefusal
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

internal class FoundationLiveSocket(
    private val task: NSURLSessionWebSocketTask,
    private val listener: LiveListener,
    private val log: VoiceLog,
) : LiveSocket {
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
            // CONSTRAINT: URLSession gives no body for a refused WebSocket handshake. These sockets open only through the relay, whose sole socket 429 is the daily limit.
            status != null && status >= HTTP_ERRORS -> listener.refused(GeminiRefusal.ofRelaySocket(status))
            task.closeCode != NSURLSessionWebSocketCloseCodeInvalid -> listener.closed(task.closeCode.toInt())
            else -> listener.closed(LiveTranscribeWire.NO_ANSWER)
        }
    }

    private companion object {
        const val HTTP_ERRORS = 400
    }
}
