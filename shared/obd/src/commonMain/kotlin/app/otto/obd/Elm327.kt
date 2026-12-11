package app.otto.obd

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

suspend fun <T> ByteLink.elm327(block: suspend Elm327.() -> T): T = coroutineScope {
    val inbox = Channel<ByteArray>(Channel.UNLIMITED)
    val pump = launch(start = CoroutineStart.UNDISPATCHED) {
        incoming.collect { inbox.send(it) }
        inbox.close()
    }
    try {
        Elm327(this@elm327, inbox).block()
    } finally {
        pump.cancel()
    }
}

class Elm327 internal constructor(
    private val link: ByteLink,
    private val inbox: ReceiveChannel<ByteArray>,
) {
    private val lock = Mutex()
    private var lastReplyLate = false

    internal suspend fun send(command: String, timeout: Duration): List<String>? = lock.withLock {
        if (lastReplyLate) withTimeoutOrNull(LATE_REPLY_GRACE) { readUntilPrompt() }
        while (inbox.tryReceive().isSuccess) Unit
        link.write("$command\r".encodeToByteArray())
        val reply = withTimeoutOrNull(timeout) { readUntilPrompt() }
        lastReplyLate = reply == null
        reply?.let { replyLines(it, command) }
    }

    internal suspend fun request(
        request: List<Int>,
        timeout: Duration = OBD_REPLY,
    ): Reading<List<List<Int>>> {
        val lines = send(request.joinToString("") { it.hexByte() }, timeout) ?: return Reading.NotRead.TimedOut
        return obdReply(lines, request)
    }

    private suspend fun readUntilPrompt(): String {
        val text = StringBuilder()
        while (true) {
            val chunk = inbox.receive().decodeToString()
            val prompt = chunk.indexOf('>')
            if (prompt >= 0) return text.append(chunk, 0, prompt).toString()
            text.append(chunk)
        }
    }

    internal companion object {
        val AT_REPLY = 2.seconds
        val RESET_REPLY = 5.seconds
        val OBD_REPLY = 5.seconds
        val FIRST_OBD_REPLY = 15.seconds
        private val LATE_REPLY_GRACE = 1.seconds
    }
}
