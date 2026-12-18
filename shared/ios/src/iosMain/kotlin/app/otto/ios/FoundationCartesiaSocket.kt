package app.otto.ios

import app.otto.cartesia.CartesiaFailed
import app.otto.cartesia.CartesiaSocket
import app.otto.cartesia.SocketListener
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURLSessionWebSocketCloseCodeInvalid
import platform.Foundation.NSURLSessionWebSocketCloseCodeNormalClosure
import platform.Foundation.NSURLSessionWebSocketMessage
import platform.Foundation.NSURLSessionWebSocketTask

internal class FoundationCartesiaSocket(
    private val task: NSURLSessionWebSocketTask,
    private val listener: SocketListener,
    private val what: String,
    private val log: VoiceLog,
) : CartesiaSocket {
    private val lock = SynchronizedObject()
    private var over = false

    fun start() {
        task.resume()
        receive()
        task.sendPingWithPongReceiveHandler { error -> if (error == null) listener.opened() }
    }

    override fun sendText(text: String): Boolean = send(NSURLSessionWebSocketMessage(string = text))

    override fun sendBytes(bytes: ByteArray): Boolean = send(NSURLSessionWebSocketMessage(data = bytes.toNsData()))

    override fun close() {
        if (end()) task.cancelWithCloseCode(NSURLSessionWebSocketCloseCodeNormalClosure, null)
    }

    private fun send(message: NSURLSessionWebSocketMessage): Boolean {
        if (synchronized(lock) { over }) return false
        task.sendMessage(message) { error ->
            error?.let { log.write("cartesia_send failed what=${what.replace(' ', '_')}: ${it.localizedDescription}") }
        }
        return true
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
            status != null && status >= HTTP_ERRORS -> listener.failed(CartesiaFailed.refused(what, status, ""))
            task.closeCode != NSURLSessionWebSocketCloseCodeInvalid -> listener.closed(task.closeCode.toInt())
            else -> listener.closed(CartesiaFailed.NO_ANSWER)
        }
    }

    private companion object {
        const val HTTP_ERRORS = 400
    }
}
