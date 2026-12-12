package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

val TRANSCRIPT_KEPT_FOR = 365.days

class CallHistory(
    private val file: PastCallsFile,
    private val unreadable: UnreadableCalls,
    private val now: () -> Instant,
    private val log: VoiceLog,
) {
    private sealed interface Read {
        data class Good(val calls: List<PastCall>) : Read

        data class Bad(val text: String) : Read
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private val state = MutableStateFlow<PastCalls>(PastCalls.Loading)
    private val outcomes = MutableSharedFlow<CallSave>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val calls: StateFlow<PastCalls> = state.asStateFlow()
    val saves: SharedFlow<CallSave> = outcomes.asSharedFlow()

    suspend fun load() = lock.withLock {
        state.value = try {
            loaded()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("past calls not read: $e")
            PastCalls.Unreadable
        }
    }

    suspend fun keep(call: PastCall): CallSave {
        val outcome = lock.withLock {
            try {
                change { it + call }
                CallSave.Saved
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.write("call not saved: $e")
                CallSave.NotSaved
            }
        }
        outcomes.emit(outcome)
        return outcome
    }

    private suspend fun loaded(): PastCalls = when (val read = read()) {
        is Read.Bad -> {
            log.write("past calls unreadable")
            PastCalls.Unreadable
        }
        is Read.Good -> {
            val kept = fresh(read.calls)
            if (kept.size < read.calls.size) save(kept)
            PastCalls.Kept(kept)
        }
    }

    private suspend fun change(edit: (List<PastCall>) -> List<PastCall>) {
        val before = (state.value as? PastCalls.Kept)?.calls ?: when (val read = read()) {
            is Read.Good -> read.calls
            is Read.Bad -> {
                unreadable.keep(read.text)
                emptyList()
            }
        }
        val next = fresh(edit(before))
        save(next)
        state.value = PastCalls.Kept(next)
    }

    private suspend fun read(): Read {
        val text = file.read() ?: return Read.Good(emptyList())
        return try {
            Read.Good(json.decodeFromString<PastCallsRecord>(text).calls())
        } catch (_: SerializationException) {
            Read.Bad(text)
        }
    }

    private suspend fun save(calls: List<PastCall>) {
        file.write(json.encodeToString(PastCallsRecord.of(calls)))
    }

    private fun fresh(calls: List<PastCall>): List<PastCall> {
        val oldest = now() - TRANSCRIPT_KEPT_FOR
        return calls.filter { it.started > oldest }.sortedByDescending { it.started }
    }
}
