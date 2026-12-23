package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

val TRANSCRIPT_KEPT_FOR = 365.days
val UNREADABLE_COPY_KEPT_FOR = 30.days
val RATE_ASK_CHECKED_EVERY = 1.minutes

class CallHistory(
    private val file: PastCallsFile,
    private val unreadable: UnreadableCopy,
    private val now: () -> Instant,
    private val log: VoiceLog,
    private val sendsRatings: () -> Boolean = { false },
) {
    private sealed interface Read {
        data class Good(val kept: PastCalls.Kept) : Read

        data class Bad(val text: String) : Read
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private val state = MutableStateFlow<PastCalls>(PastCalls.Loading)
    private val outcomes = MutableSharedFlow<CallSave>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val calls: StateFlow<PastCalls> = state.asStateFlow()
    val saves: SharedFlow<CallSave> = outcomes.asSharedFlow()
    val rateAsk: Flow<RateAsk?> = combine(state, rateAskChecks()) { calls, _ -> calls.rateAsk(now()) }.distinctUntilChanged()

    suspend fun load() {
        lock.withLock {
            state.value = try {
                loaded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.write("past calls not read: $e")
                PastCalls.Unreadable
            }
            attempt("old unreadable copy not deleted") { dropStaleCopy() }
        }
    }

    suspend fun keep(call: PastCall): CallSave {
        val saved = lock.withLock { attempt("call not saved") { change { it.copy(calls = it.calls + call) } } }
        val outcome = if (saved) CallSave.Saved else CallSave.NotSaved
        outcomes.emit(outcome)
        return outcome
    }

    suspend fun delete(started: Instant): Boolean = lock.withLock {
        attempt("call not deleted") {
            change { kept ->
                val onServer = kept.calls.firstOrNull { it.started == started }?.training?.mayBeOnServer ?: true
                val deletes = if (onServer) kept.serverDeletes.queued(ServerDelete.OneCall(started)) else kept.serverDeletes
                PastCalls.Kept(kept.calls.filterNot { it.started == started }, deletes)
            }
        }
    }

    suspend fun mayBeOnServer(started: Instant): Boolean {
        if (state.value == PastCalls.Loading) load()
        return (state.value as? PastCalls.Kept)?.calls.orEmpty().any { it.started == started && it.training.mayBeOnServer }
    }

    suspend fun mark(started: Instant, training: TrainingCopy): Boolean = lock.withLock {
        attempt("call training copy not saved") {
            change { kept -> kept.copy(calls = kept.calls.map { if (it.started == started) it.trained(training) else it }) }
        }
    }

    suspend fun rate(started: Instant, rating: CallRating): Boolean = lock.withLock {
        attempt("call rating not saved") {
            change { kept -> kept.copy(calls = kept.calls.map { if (it.started == started) it.rated(rating, sendsRatings()) else it }) }
        }
    }

    suspend fun ratingCopied(started: Instant, rating: CallRating.Told, copy: RatingCopy): Boolean = lock.withLock {
        attempt("call rating copy not saved") {
            change { kept ->
                kept.copy(calls = kept.calls.map { if (it.started == started && it.rating == rating && it.ratingCopy == RatingCopy.Due) it.copy(ratingCopy = copy) else it })
            }
        }
    }

    suspend fun deleteUploaded(): Boolean = lock.withLock {
        attempt("uploaded transcripts not queued for delete") {
            change { kept -> kept.withheld { it.mayBeOnServer }.copy(serverDeletes = kept.serverDeletes.queued(ServerDelete.EveryCall)) }
        }
    }

    suspend fun withholdDue(): Boolean = lock.withLock {
        attempt("calls not withheld from training") {
            change { kept -> kept.withheld { it == TrainingCopy.Due }.let { left -> left.copy(calls = left.calls.map(PastCall::ratingWithheld)) } }
        }
    }

    suspend fun serverDeleted(done: ServerDelete): Boolean = lock.withLock {
        attempt("server delete not cleared") { change { it.copy(serverDeletes = it.serverDeletes - done) } }
    }

    suspend fun deleteAll(): Boolean = lock.withLock {
        attempt("calls not deleted") {
            val before = state.value as? PastCalls.Kept
            val onServer = before?.calls?.any { it.training.mayBeOnServer } ?: true
            val deletes = before?.serverDeletes.orEmpty().let { if (onServer) it.queued(ServerDelete.EveryCall) else it }
            unreadable.drop()
            replace(PastCalls.Kept(emptyList(), deletes))
        }
    }

    private fun rateAskChecks(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(RATE_ASK_CHECKED_EVERY)
        }
    }

    private suspend fun attempt(failure: String, work: suspend () -> Unit): Boolean = try {
        work()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("$failure: $e")
        false
    }

    private suspend fun loaded(): PastCalls = when (val read = read()) {
        is Read.Bad -> {
            log.write("past calls unreadable")
            PastCalls.Unreadable
        }
        is Read.Good -> {
            val kept = fresh(read.kept)
            if (kept.calls.size < read.kept.calls.size) save(kept)
            kept
        }
    }

    private suspend fun change(edit: (PastCalls.Kept) -> PastCalls.Kept) {
        val before = state.value as? PastCalls.Kept ?: when (val read = read()) {
            is Read.Good -> read.kept
            is Read.Bad -> {
                unreadable.keep(read.text)
                log.write("unreadable past calls set aside and replaced")
                PastCalls.Kept(emptyList())
            }
        }
        replace(fresh(edit(before)))
    }

    private suspend fun replace(next: PastCalls.Kept) = withContext(NonCancellable) {
        save(next)
        state.value = next
    }

    private suspend fun read(): Read {
        val text = file.read() ?: return Read.Good(PastCalls.Kept(emptyList()))
        return try {
            Read.Good(json.decodeFromString<PastCallsRecord>(text).kept())
        } catch (_: SerializationException) {
            Read.Bad(text)
        }
    }

    private suspend fun save(kept: PastCalls.Kept) {
        file.write(json.encodeToString(PastCallsRecord.of(kept)))
    }

    private suspend fun dropStaleCopy() {
        val keptAt = unreadable.keptAt() ?: return
        if (keptAt <= now() - UNREADABLE_COPY_KEPT_FOR) unreadable.drop()
    }

    private fun oldest(): Instant = now() - TRANSCRIPT_KEPT_FOR

    private fun fresh(kept: PastCalls.Kept): PastCalls.Kept {
        val oldest = oldest()
        return kept.copy(calls = kept.calls.filter { it.started > oldest }.sortedByDescending { it.started })
    }

    private fun PastCalls.Kept.withheld(which: (TrainingCopy) -> Boolean): PastCalls.Kept =
        copy(calls = calls.map { if (which(it.training)) it.trained(TrainingCopy.Withheld) else it })
}
