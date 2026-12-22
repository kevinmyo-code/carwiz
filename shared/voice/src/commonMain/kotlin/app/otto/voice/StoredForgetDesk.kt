package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class StoredForgetDesk(
    private val memory: CallMemory,
    private val history: CallHistory,
    private val deletion: PastCallDeletion,
    private val carName: (CarId) -> String?,
    private val work: CoroutineScope,
) : ForgetDesk {
    override suspend fun notes(): List<SavedNote>? = when (val shelf = memory.shelf.first { it != MemoryShelf.Loading }) {
        is MemoryShelf.Kept -> notesIn(shelf.store)
        MemoryShelf.Loading, MemoryShelf.Unreadable -> null
    }

    override suspend fun calls(): List<SavedCall>? {
        if (history.calls.value == PastCalls.Loading) history.load()
        return (history.calls.value as? PastCalls.Kept)?.calls?.map { SavedCall(it.started, it.car) }
    }

    override suspend fun forget(note: MemoryItem): Forgetting = work.async { memory.forget(note) }.await()

    override suspend fun putBack(note: Forgotten): Boolean = work.async { memory.restore(note) }.await()

    override suspend fun forgetEverything(): Boolean = work.async { memory.forgetEverything() }.await()

    override suspend fun deleteCall(started: Instant): CallsDeleted = deleting { deletion.delete(started) }

    override suspend fun deleteAllCalls(): CallsDeleted = deleting { deletion.deleteAll() }

    private suspend fun deleting(delete: suspend () -> PastCallDeleted): CallsDeleted {
        val running = work.async { delete() }
        return when (withTimeoutOrNull(ANSWER_WITHIN) { running.await() }) {
            PastCallDeleted.Done -> CallsDeleted.Done
            PastCallDeleted.NotesKept -> CallsDeleted.NotesKept
            PastCallDeleted.NotDeleted -> CallsDeleted.NotDeleted
            null -> CallsDeleted.StillDeleting
        }
    }

    private fun notesIn(store: MemoryStore): List<SavedNote> =
        store.profile.values.map { SavedNote(MemoryItem.Profile(it.answer.slot), it.answer.words) } +
            store.memories.sortedByDescending { it.lastMentioned }.map { SavedNote(MemoryItem.Learned(it.id), it.text, it.car?.let(carName)) } +
            store.notes.sortedByDescending { it.call }.map { SavedNote(MemoryItem.Note(it.call), it.text, it.car?.let(carName)) }

    private companion object {
        val ANSWER_WITHIN = (TOOL_TIMEOUT_MS - 2_000).milliseconds
    }
}
