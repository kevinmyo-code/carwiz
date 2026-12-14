package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DistillJob(
    private val book: MemoryBook,
    private val calls: StateFlow<PastCalls>,
    private val distiller: CallDistiller,
    private val onACall: () -> Boolean,
    private val log: VoiceLog,
) {
    private val lock = Mutex()

    suspend fun run() {
        lock.withLock {
            val pending = book.kept()?.pending ?: return@withLock log.write("distil waits: the memory file is unreadable")
            for (call in pending) {
                if (onACall() || !distil(call)) return@withLock
            }
        }
    }

    private suspend fun distil(started: Instant): Boolean {
        val kept = when (val history = calls.first { it != PastCalls.Loading }) {
            is PastCalls.Kept -> history.calls
            PastCalls.Unreadable, PastCalls.Loading -> return false.also { log.write("distil waits: past calls are unreadable") }
        }
        val call = kept.firstOrNull { it.started == started } ?: return book.skipped(started, "the call was deleted")
        val known = book.kept()?.knownFor(call.carId) ?: return false
        return when (val distilled = ask(call, known)) {
            is Distilled.Changes -> book.distilled(call, distilled)?.let { gated ->
                log.write("distil done call=${started.toEpochMilliseconds()} kept=${gated.kept.size} refused=${gated.refused.joinToString(";").ifEmpty { "none" }}")
                true
            } ?: false
            is Distilled.Retry -> false.also { log.write("distil retry later call=${started.toEpochMilliseconds()} reason=${distilled.reason}") }
            is Distilled.Failed -> book.failed(started, distilled.reason).also { log.write("distil failed call=${started.toEpochMilliseconds()} reason=${distilled.reason}") }
        }
    }

    private suspend fun ask(call: PastCall, known: List<Remembered>): Distilled = try {
        distiller.distill(call, known)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Distilled.Failed("distiller threw ${e::class.simpleName}")
    }
}
