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
) : CallDeletes {
    private enum class Step { Sent, Idle, Retry }

    private val sending = Mutex()

    suspend fun run() {
        if (history.calls.value == PastCalls.Loading) history.load()
        allowed.collectLatest { on -> keepSending(uploading = on) }
    }

    suspend fun deleteUploaded(): DeleteOutcome = deleting { history.deleteUploaded() }

    override suspend fun deleteCall(started: Instant): DeleteOutcome = deleting { history.delete(started) }

    override suspend fun deleteAllCalls(): DeleteOutcome = deleting { history.deleteAll() }

    suspend fun <T> held(work: suspend () -> T): T = sending.withLock { work() }

    private suspend fun deleting(onPhone: suspend () -> Boolean): DeleteOutcome = sending.withLock {
        when {
            !onPhone() -> DeleteOutcome.NotDeleted
            sendDeletes() -> DeleteOutcome.Deleted
            else -> DeleteOutcome.ServerCopyLater
        }
    }

    private suspend fun keepSending(uploading: Boolean) {
        var wait = firstWait
        while (true) {
            history.calls.first { owedDeletes(it).isNotEmpty() || (uploading && oldestDue(it) != null) }
            when (sending.withLock { sendNext(uploading, wait) }) {
                Step.Sent -> wait = firstWait
                Step.Idle -> return
                Step.Retry -> {
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(longestWait)
                }
            }
        }
    }

    private suspend fun sendNext(uploading: Boolean, wait: Duration): Step {
        if (allowed.value != uploading) return Step.Idle
        if (!sendDeletes()) return Step.Retry
        if (!uploading) return Step.Sent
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

    private suspend fun sendDeletes(): Boolean {
        while (true) {
            val next = owedDeletes(history.calls.value).firstOrNull() ?: return true
            val answer = when (next) {
                is ServerDelete.OneCall -> server.delete(next.started)
                ServerDelete.EveryCall -> server.deleteAll()
            }
            if (!answer.done("server transcript delete kept for later") || !history.serverDeleted(next)) return false
        }
    }

    private suspend fun saved(call: PastCall, training: TrainingCopy, wait: Duration): Step {
        if (history.mark(call.started, training)) return Step.Sent
        log.write("transcript upload state not saved, retry in $wait")
        return Step.Retry
    }

    private fun owedDeletes(calls: PastCalls): List<ServerDelete> = (calls as? PastCalls.Kept)?.serverDeletes.orEmpty()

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
