package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TranscriptUploader(
    private val history: CallHistory,
    private val server: TranscriptUploads,
    private val allowed: StateFlow<Boolean>,
    private val log: VoiceLog,
    private val firstWait: Duration = FIRST_WAIT,
    private val longestWait: Duration = LONGEST_WAIT,
) {
    private enum class Step { Sent, Idle, Retry }

    private val sending = Mutex()

    suspend fun run() {
        if (history.calls.value == PastCalls.Loading) history.load()
        allowed.collectLatest { on -> if (on) keepSending() }
    }

    suspend fun deleteUploaded(): Boolean = sending.withLock {
        history.withholdAll() && server.deleteAll().done("uploaded transcripts not deleted")
    }

    suspend fun deleteCall(started: Instant): Boolean = sending.withLock {
        val onServer = kept()?.firstOrNull { it.started == started }?.training?.mayBeOnServer ?: true
        (!onServer || server.delete(started).done("uploaded transcript not deleted")) && history.delete(started)
    }

    suspend fun deleteAllCalls(): Boolean = sending.withLock {
        val onServer = kept()?.any { it.training.mayBeOnServer } ?: true
        (!onServer || server.deleteAll().done("uploaded transcripts not deleted")) && history.deleteAll()
    }

    suspend fun <T> held(work: suspend () -> T): T = sending.withLock { work() }

    private suspend fun keepSending() {
        var wait = firstWait
        while (true) {
            history.calls.first { oldestDue(it) != null }
            when (sending.withLock { sendOldest(wait) }) {
                Step.Sent -> wait = firstWait
                Step.Idle -> return
                Step.Retry -> {
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(longestWait)
                }
            }
        }
    }

    private suspend fun sendOldest(wait: Duration): Step {
        if (!allowed.value) return Step.Idle
        val call = oldestDue(history.calls.value) ?: return Step.Sent
        return when (val answer = server.upload(call)) {
            ServerAnswer.Done -> saved(call, TrainingCopy.Sent, wait)
            is ServerAnswer.Refused -> {
                log.write("transcript upload refused, not sent again: ${answer.why}")
                saved(call, TrainingCopy.Refused, wait)
            }
            is ServerAnswer.Failed -> {
                log.write("transcript upload failed, retry in $wait: ${answer.why}")
                Step.Retry
            }
        }
    }

    private suspend fun saved(call: PastCall, training: TrainingCopy, wait: Duration): Step {
        if (history.mark(call.started, training)) return Step.Sent
        log.write("transcript upload state not saved, retry in $wait")
        return Step.Retry
    }

    private fun kept(): List<PastCall>? = (history.calls.value as? PastCalls.Kept)?.calls

    private fun oldestDue(calls: PastCalls): PastCall? = (calls as? PastCalls.Kept)?.calls?.lastOrNull { it.training == TrainingCopy.Due }

    private fun ServerAnswer.done(failure: String): Boolean = when (this) {
        ServerAnswer.Done -> true
        is ServerAnswer.Refused -> false.also { log.write("$failure: $why") }
        is ServerAnswer.Failed -> false.also { log.write("$failure: $why") }
    }

    companion object {
        val FIRST_WAIT = 15.seconds
        val LONGEST_WAIT = 30.minutes
    }
}
