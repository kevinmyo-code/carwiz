package app.otto.obd

import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val NUL: Byte = 0

internal typealias HeldSend = suspend (String, Duration) -> List<String>?

suspend fun <T> ByteLink.elm327(
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
    block: suspend Elm327.() -> T,
): T = coroutineScope {
    val elm = Elm327(this@elm327, log, time)
    val pump = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            incoming.collect(elm::heard)
        } finally {
            elm.close(LinkEnd.BluetoothBroke)
        }
    }
    try {
        elm.block()
    } finally {
        pump.cancel()
    }
}

class Elm327 internal constructor(
    private val link: ByteLink,
    private val debugLog: DebugLog,
    internal val time: TimeSource,
) {
    private val inbox = Channel<ByteArray>(Channel.UNLIMITED)
    private val ending = CompletableDeferred<LinkEnd>()
    private val lock = Mutex()
    private var lastReplyLate = false
    private var lastReplyHides: HiddenReply? = null
    private var failedReads = 0
    private var unanswered = 0
    private var rejected = emptySet<AdapterSetting>()
    @Volatile private var askedForTheCar = false
    @Volatile private var answeredForTheCar = false

    internal val hung: Boolean get() = askedForTheCar && !answeredForTheCar

    internal fun heard(bytes: ByteArray) {
        inbox.trySend(bytes.filter { it != NUL }.toByteArray())
    }

    internal suspend fun awaitClosed(): LinkEnd = ending.await()

    internal fun close(end: LinkEnd) {
        inbox.close()
        ending.complete(end)
    }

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
        write("$command\r")
        val reply = withTimeoutOrNull(timeout) { readUntilPrompt() }
        val took = sent.elapsedNow().inWholeMilliseconds
        when {
            reply == null -> log(if (logsAnswer) "< no reply after $took ms" else "< no reply to $command after $took ms")
            logsAnswer -> log("< ${shown(reply, lastReplyHides)} ($took ms)")
        }
        lastReplyLate = reply == null
        if (reply == null) countUnanswered()
        return reply?.let { replyLines(it, command) }
    }

    private suspend fun write(text: String) {
        if (ending.isCompleted) throw LinkClosedException()
        try {
            link.write(text.encodeToByteArray())
        } catch (e: LinkClosedException) {
            log("closing the link: a write failed")
            close(LinkEnd.BluetoothBroke)
            throw e
        }
    }

    private fun countUnanswered() {
        if (++unanswered < DEAD_AFTER_UNANSWERED) return
        log("closing the link: $unanswered commands in a row got no prompt")
        close(LinkEnd.AdapterStoppedAnswering)
        throw LinkClosedException()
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
        write(STOPS_A_COMMAND)
        return withTimeoutOrNull(AT_REPLY) { readUntilPrompt() }
    }

    internal suspend fun request(
        request: List<Int>,
        timeout: Duration = OBD_REPLY,
        noDataMeansAsleep: Boolean = true,
        hides: HiddenReply? = null,
        noDataLosesTheNextAnswer: Boolean = false,
    ): Reading<CarAnswers> {
        val reading = exchange(request, timeout, hides, noDataLosesTheNextAnswer)
        if (reading is Reading.Read) {
            failedReads = 0
            return reading
        }
        if (reading == Reading.NotRead.NoData && !noDataMeansAsleep) return reading
        if (++failedReads < REINIT_AFTER_FAILED_READS) return reading
        failedReads = 0
        log("re-init after $REINIT_AFTER_FAILED_READS failed reads")
        return if (reinit()) exchange(request, timeout, hides, noDataLosesTheNextAnswer) else reading
    }

    private suspend fun reinit(): Boolean {
        send("ATPC", AT_REPLY)
        return resetWhole() && exchange(CAR_PROBE, FIRST_OBD_REPLY) is Reading.Read
    }

    private suspend fun resetWhole(): Boolean = try {
        alone { send -> withContext(NonCancellable) { reset(send, rejected) } } != null
    } finally {
        currentCoroutineContext().ensureActive()
    }

    internal suspend fun reset(send: HeldSend, rejectedBefore: Set<AdapterSetting>): Map<AdapterSetting, SettingReply>? {
        if (send("ATZ", RESET_REPLY) == null) {
            log("adapter silent")
            return null
        }
        val replies = AdapterSetting.entries.associateWith { setting ->
            if (setting in rejectedBefore) {
                log("skip ${setting.command}, rejected before")
                SettingReply.Rejected
            } else {
                send(setting.command, AT_REPLY).settingReply()
            }
        }
        rejected = replies.filterValues { it == SettingReply.Rejected }.keys
        return replies
    }

    internal suspend fun exchange(
        request: List<Int>,
        timeout: Duration,
        hides: HiddenReply? = null,
        noDataLosesTheNextAnswer: Boolean = false,
    ): Reading<CarAnswers> = lock.withLock {
        val reading = exchangeHeld(request, timeout, hides)
        if (noDataLosesTheNextAnswer && reading == Reading.NotRead.NoData) {
            log("sending a spare request, because the car loses its next answer")
            exchangeHeld(CAR_PROBE, timeout)
        }
        reading
    }

    private suspend fun exchangeHeld(request: List<Int>, timeout: Duration, hides: HiddenReply? = null): Reading<CarAnswers> {
        askedForTheCar = true
        val lines = sendHeld(commandFor(request), timeout, hides) ?: return Reading.NotRead.TimedOut
        answeredForTheCar = true
        return obdReply(lines, request)
    }

    internal fun log(message: String) = debugLog.write(LogTopic.Elm, message)

    private suspend fun readUntilPrompt(): String {
        val text = StringBuilder()
        while (true) {
            val chunk = inbox.receiveCatching().getOrNull()?.decodeToString() ?: throw LinkClosedException()
            val prompt = chunk.indexOf('>')
            if (prompt >= 0) {
                unanswered = 0
                return text.append(chunk, 0, prompt).toString()
            }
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
        private const val DEAD_AFTER_UNANSWERED = 4
    }
}
