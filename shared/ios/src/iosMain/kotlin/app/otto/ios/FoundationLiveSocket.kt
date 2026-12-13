package app.otto.ios

import app.otto.voice.VoiceLog
import app.otto.voice.gemini.LiveListener
import app.otto.voice.gemini.LiveSocket
import app.otto.voice.gemini.LiveTranscribeWire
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
                if (end()) listener.closed(closeCode())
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

    private fun closeCode(): Int {
        val status = (task.response as? NSHTTPURLResponse)?.statusCode?.toInt()
        return when {
            status != null && status >= HTTP_ERRORS -> status
            task.closeCode != NSURLSessionWebSocketCloseCodeInvalid -> task.closeCode.toInt()
            else -> LiveTranscribeWire.NO_ANSWER
        }
    }

    private companion object {
        const val HTTP_ERRORS = 400
    }
}
