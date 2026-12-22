package app.otto.obd

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private const val NUL: Byte = 0

internal typealias HeldSend = suspend (String, Duration) -> List<String>?

suspend fun <T> ByteLink.elm327(
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
    block: suspend Elm327.() -> T,
): T = coroutineScope {
    val inbox = Channel<ByteArray>(Channel.UNLIMITED)
    val closed = Job()
    val pump = launch(start = CoroutineStart.UNDISPATCHED) {
        incoming.collect { bytes -> inbox.send(bytes.filter { it != NUL }.toByteArray()) }
        inbox.close()
        closed.complete()
    }
    try {
        Elm327(this@elm327, inbox, closed, log, time).block()
    } finally {
        pump.cancel()
    }
}

class Elm327 internal constructor(
    private val link: ByteLink,
    private val inbox: ReceiveChannel<ByteArray>,
    internal val closed: Job,
    private val debugLog: DebugLog,
    internal val time: TimeSource,
) {
    private val lock = Mutex()
    private var lastReplyLate = false
    private var lastReplyHides: HiddenReply? = null
    private var failedReads = 0

    internal suspend fun send(command: String, timeout: Duration, hides: HiddenReply? = null): List<String>? =
        lock.withLock { sendHeld(command, timeout, hides) }

    internal suspend fun sendUnloggedIfAnswered(command: String, timeout: Duration) {
        lock.withLock { sendHeld(command, timeout, hides = null, logsAnswer = false) }
    }

    internal suspend fun <T> alone(block: suspend (send: HeldSend) -> T): T =
        lock.withLock { block { command, timeout -> sendHeld(command, timeout, null) } }

    private suspend fun sendHeld(command: String, timeout: Duration, hides: HiddenReply?, logsAnswer: Boolean = true): List<String>? {
        finishLastReply()
        if (logsAnswer) log("> $command")
        val sent = time.markNow()
        lastReplyHides = lastReplyHides.takeIf { lastReplyLate } ?: hides
        lastReplyLate = true
        link.write("$command\r".encodeToByteArray())
        val reply = withTimeoutOrNull(timeout) { readUntilPrompt() }
        val took = sent.elapsedNow().inWholeMilliseconds
        when {
            reply == null -> log(if (logsAnswer) "< no reply after $took ms" else "< no reply to $command after $took ms")
            logsAnswer -> log("< ${shown(reply, lastReplyHides)} ($took ms)")
        }
        lastReplyLate = reply == null
        return reply?.let { replyLines(it, command) }
    }

    private suspend fun finishLastReply() {
        if (lastReplyLate) {
            val late = withTimeoutOrNull(LATE_REPLY_GRACE) { readUntilPrompt() } ?: stopLastCommand()
            if (late != null) log("< late ${shown(late, lastReplyHides)}")
            lastReplyLate = late == null
        }
        val stale = StringBuilder()
        while (true) stale.append(inbox.tryReceive().getOrNull()?.decodeToString() ?: break)
        if (stale.isNotEmpty()) log("dropped ${shown(stale.toString(), lastReplyHides)}")
    }

    private suspend fun stopLastCommand(): String? {
        log("stopping the last command")
        link.write(STOPS_A_COMMAND.encodeToByteArray())
        return withTimeoutOrNull(AT_REPLY) { readUntilPrompt() }
    }

    internal suspend fun request(
        request: List<Int>,
        timeout: Duration = OBD_REPLY,
        noDataMeansAsleep: Boolean = true,
        hides: HiddenReply? = null,
    ): Reading<CarAnswers> {
        val reading = exchange(request, timeout, hides)
        if (reading is Reading.Read) {
            failedReads = 0
            return reading
        }
        if (reading == Reading.NotRead.NoData && !noDataMeansAsleep) return reading
        if (++failedReads < REINIT_AFTER_FAILED_READS) return reading
        failedReads = 0
        log("re-init after $REINIT_AFTER_FAILED_READS failed reads")
        return if (reinitProtocol()) exchange(request, timeout, hides) else reading
    }

    private suspend fun reinitProtocol(): Boolean {
        send("ATPC", AT_REPLY)
        send(AdapterSetting.AutomaticProtocol.command, AT_REPLY)
        return exchange(CAR_PROBE, FIRST_OBD_REPLY) is Reading.Read
    }

    internal suspend fun exchange(request: List<Int>, timeout: Duration, hides: HiddenReply? = null): Reading<CarAnswers> {
        val lines = send(commandFor(request), timeout, hides) ?: return Reading.NotRead.TimedOut
        return obdReply(lines, request)
    }

    internal suspend fun clear(): ClearReply =
        send(CLEAR_SERVICE.hexByte(), OBD_REPLY)?.let(::clearReply) ?: ClearReply.NotAnswered(Reading.NotRead.TimedOut)

    internal fun log(message: String) = debugLog.write(LogTopic.Elm, message)

    private suspend fun readUntilPrompt(): String {
        val text = StringBuilder()
        while (true) {
            val chunk = inbox.receiveCatching().getOrNull()?.decodeToString() ?: throw LinkClosedException()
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
        val CAR_PROBE = listOf(0x01, 0x00)
        val UDS_CAR_PROBE = listOf(0x22, 0xF8, 0x10)
        private val LATE_REPLY_GRACE = 1.seconds
        private const val STOPS_A_COMMAND = " "
        private const val REINIT_AFTER_FAILED_READS = 3
    }
}
