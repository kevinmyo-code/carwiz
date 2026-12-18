package app.otto.gemini

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

fun interface GeminiLiveTokens {
    suspend fun current(): String
}

class TokenLiveSockets(
    private val tokens: GeminiLiveTokens,
    private val scope: CoroutineScope,
    private val open: (url: String, listener: LiveListener) -> LiveSocket,
) : LiveSockets {
    override fun open(listener: LiveListener): LiveSocket = PendingSocket(listener).also { it.connect() }

    private inner class PendingSocket(private val listener: LiveListener) : LiveSocket {
        private val lock = SynchronizedObject()
        private val queued = mutableListOf<String>()
        private var socket: LiveSocket? = null
        private var closed = false
        private var fetching: Job? = null

        fun connect() {
            val job = scope.launch { attach(tokenOrNull() ?: return@launch) }
            synchronized(lock) { if (closed) job.cancel() else fetching = job }
        }

        override fun send(text: String): Boolean = synchronized(lock) {
            if (closed) false else socket?.send(text) ?: queued.add(text)
        }

        override fun close() {
            val open = synchronized(lock) {
                closed = true
                fetching?.cancel()
                socket
            }
            open?.close()
        }

        private suspend fun tokenOrNull(): String? = try {
            tokens.current()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (!synchronized(lock) { closed }) listener.refused(failure)
            null
        }

        private fun attach(token: String) {
            val real = open(LiveTranscribeWire.constrainedUrl(token), listener)
            val flushed = synchronized(lock) {
                if (!closed) {
                    queued.forEach(real::send)
                    queued.clear()
                    socket = real
                }
                !closed
            }
            if (!flushed) real.close()
        }
    }
}
