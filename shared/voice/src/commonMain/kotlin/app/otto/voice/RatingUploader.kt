package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RatingUploader(
    private val history: CallHistory,
    private val server: TranscriptUploads,
    private val allowed: StateFlow<Boolean>,
    private val log: VoiceLog,
    private val firstWait: Duration = TranscriptUploader.FIRST_WAIT,
    private val longestWait: Duration = TranscriptUploader.LONGEST_WAIT,
) {
    private data class DueRating(val started: Instant, val rating: CallRating.Told)

    private val sending = Mutex()

    suspend fun run() {
        if (history.calls.value == PastCalls.Loading) history.load()
        allowed.collectLatest { on -> if (on) keepSending() }
    }

    suspend fun <T> held(work: suspend () -> T): T = sending.withLock { work() }

    private suspend fun keepSending() {
        var wait = firstWait
        while (true) {
            history.calls.first { oldestDue(it) != null }
            if (sending.withLock { sentNext(wait) }) {
                wait = firstWait
            } else {
                delay(wait)
                wait = (wait * 2).coerceAtMost(longestWait)
            }
        }
    }

    private suspend fun sentNext(wait: Duration): Boolean {
        val due = oldestDue(history.calls.value) ?: return true
        val copy = when (val answer = server.rate(due.started, due.rating)) {
            ServerAnswer.Done -> RatingCopy.Sent
            is ServerAnswer.Refused -> {
                log.write("call rating refused, not sent again: ${answer.why}")
                RatingCopy.NotSent
            }
            is ServerAnswer.Failed -> {
                log.write("call rating upload failed, retry in $wait: ${answer.why}")
                return false
            }
        }
        return history.ratingCopied(due.started, due.rating, copy)
    }

    private fun oldestDue(calls: PastCalls): DueRating? =
        (calls as? PastCalls.Kept)?.calls?.asReversed()?.firstNotNullOfOrNull { call ->
            val rating = call.rating as? CallRating.Told
            if (rating != null && call.ratingCopy == RatingCopy.Due && call.training == TrainingCopy.Sent) DueRating(call.started, rating) else null
        }
}
