package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class MemoryBook(private val file: MemoryFile, private val now: () -> Instant, private val log: VoiceLog) {
    private sealed interface Shelf {
        data object Loading : Shelf

        data class Kept(val store: MemoryStore) : Shelf

        data object Unreadable : Shelf
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private val shelf = MutableStateFlow<Shelf>(Shelf.Loading)

    suspend fun load() {
        lock.withLock { shelf.value = read() }
    }

    suspend fun recall(): Recall = when (val read = shelf.first { it != Shelf.Loading }) {
        is Shelf.Kept -> RecallSlice.of(MemoryAge.aged(read.store, now()), now())
        Shelf.Unreadable, Shelf.Loading -> Recall.Unreadable
    }

    suspend fun kept(): MemoryStore? = lock.withLock { (loaded() as? Shelf.Kept)?.store }

    suspend fun track(call: PastCall): Boolean = change("call not tracked") { it.tracked(call) }

    suspend fun skipped(call: Instant, reason: String): Boolean = change("skip not saved") { it.skipped(call, reason) }

    suspend fun skippedAll(reason: String): Boolean = change("skip of every call not saved") { it.skippedAll(reason) }

    suspend fun wipe(): Boolean = lock.withLock {
        try {
            file.delete()
            shelf.value = Shelf.Kept(MemoryStore.Empty)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("memory not wiped: $e")
            false
        }
    }

    suspend fun failed(call: Instant, reason: String): Boolean = change("failed distil not saved") { it.failed(call, reason) }

    suspend fun distilled(call: PastCall, changes: Distilled.Changes): DistilSave {
        var outcome: DistilSave = DistilSave.NoLongerPending
        val saved = change("distil not saved") { store ->
            if (store.ledger[call.started] !is DistillState.Pending) return@change store
            val checked = MemoryGate.check(changes, store.knownFor(call.carId), call.carId)
            outcome = DistilSave.Kept(checked)
            store.distilled(call, checked.kept, checked.note)
        }
        return if (saved) outcome else DistilSave.NotSaved
    }

    private suspend fun change(failure: String, edit: (MemoryStore) -> MemoryStore): Boolean = lock.withLock {
        val kept = loaded() as? Shelf.Kept ?: run {
            log.write("$failure: the memory file is unreadable")
            return@withLock false
        }
        try {
            val next = MemoryAge.aged(edit(kept.store), now())
            file.write(json.encodeToString(MemoryRecord.of(next)))
            shelf.value = Shelf.Kept(next)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("$failure: $e")
            false
        }
    }

    private suspend fun loaded(): Shelf {
        if (shelf.value == Shelf.Loading) shelf.value = read()
        return shelf.value
    }

    private suspend fun read(): Shelf {
        val text = try {
            file.read() ?: return Shelf.Kept(MemoryStore.Empty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("memory not read: $e")
            return Shelf.Unreadable
        }
        return try {
            Shelf.Kept(json.decodeFromString<MemoryRecord>(text).store())
        } catch (e: SerializationException) {
            log.write("memory unreadable: ${e::class.simpleName}")
            Shelf.Unreadable
        } catch (e: IllegalArgumentException) {
            log.write("memory unreadable: ${e.message}")
            Shelf.Unreadable
        }
    }
}
