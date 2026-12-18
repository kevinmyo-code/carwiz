package app.otto.voice

import app.otto.model.CarId
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class MemoryBook(private val file: MemoryFile, private val copy: UnreadableCopy, private val now: () -> Instant, private val log: VoiceLog) {
    private sealed interface Shelf {
        data object Loading : Shelf

        data class Kept(val store: MemoryStore) : Shelf

        data class Damaged(val text: String) : Shelf

        data object Unreadable : Shelf
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private val shelf = MutableStateFlow<Shelf>(Shelf.Loading)

    val shown: Flow<MemoryShelf> = shelf.map { read ->
        when (read) {
            Shelf.Loading -> MemoryShelf.Loading
            is Shelf.Kept -> MemoryShelf.Kept(MemoryAge.aged(read.store, now()))
            is Shelf.Damaged, Shelf.Unreadable -> MemoryShelf.Unreadable
        }
    }

    suspend fun load() {
        lock.withLock {
            shelf.value = read()
            attempt("old unreadable memory copy not deleted") { dropStaleCopy() }
        }
    }

    suspend fun recall(): Recall = when (val read = shelf.first { it != Shelf.Loading }) {
        is Shelf.Kept -> RecallSlice.of(MemoryAge.aged(read.store, now()), now())
        is Shelf.Damaged, Shelf.Unreadable, Shelf.Loading -> Recall.Unreadable
    }

    suspend fun kept(): MemoryStore? = lock.withLock { (loaded() as? Shelf.Kept)?.store }

    suspend fun track(call: PastCall): Boolean = change("call not tracked") { it.tracked(call) }

    suspend fun skipped(call: Instant, reason: String): Boolean = change("skip not saved") { it.skipped(call, reason) }

    suspend fun skippedPending(reason: String): Boolean = lock.withLock {
        if (shelf.value == Shelf.Unreadable) shelf.value = read()
        val store = (loaded() as? Shelf.Kept)?.store ?: return@withLock false.also { log.write("pending calls not skipped: the memory file is unreadable") }
        attempt("skip of pending calls not saved") { save(store, store.skippedPending(reason), replacing = false) }
    }

    suspend fun forgetCall(call: Instant): Boolean = change("deleted call not forgotten") { it.forgotCall(call) }

    suspend fun forgetAllCalls(): Boolean = change("deleted calls not forgotten") { it.forgotAllCalls() } && dropCopy()

    suspend fun forgetCar(car: CarId): Boolean = change("deleted car not forgotten") { it.forgotCar(car) }

    suspend fun forget(item: MemoryItem): Forgetting {
        var taken: Forgotten? = null
        val saved = change("memory not forgotten") { store ->
            taken = store.taken(item)
            store.forgot(item)
        }
        return when {
            !saved -> Forgetting.Failed
            else -> taken?.let(Forgetting::Forgot) ?: Forgetting.NothingThere
        }
    }

    suspend fun restore(item: Forgotten, carKnown: suspend (CarId) -> Boolean): Boolean = change("forgotten memory not put back") { store ->
        val car = when (item) {
            is Forgotten.Learned -> item.memory.car
            is Forgotten.Note -> item.note.car
            is Forgotten.Profile -> null
        }
        if (car != null && !carKnown(car)) store else store.restored(item)
    }

    suspend fun forgetEverything(): Boolean = change("memory not forgotten") { it.forgotEverything() } && dropCopy()

    suspend fun wipe(): Boolean = lock.withLock {
        attempt("memory not wiped") {
            file.delete()
            copy.drop()
            shelf.value = Shelf.Kept(MemoryStore.Empty)
        }
    }

    suspend fun failed(call: Instant, reason: String): Boolean = change("failed distil not saved") { it.failed(call, reason) }

    suspend fun distilled(call: PastCall, changes: Distilled.Changes, carKnown: suspend (CarId) -> Boolean): DistilSave {
        var outcome: DistilSave = DistilSave.NoLongerPending
        val saved = change("distil not saved") { store ->
            if (store.ledger[call.started] !is DistillState.Pending) return@change store
            val car = call.carId
            if (car != null && !carKnown(car)) {
                outcome = DistilSave.CarGone
                return@change store.skipped(call.started, MemoryStore.CAR_DELETED)
            }
            val checked = MemoryGate.check(changes, store.knownFor(car), car)
            outcome = DistilSave.Kept(checked)
            store.distilled(call, checked.kept, checked.note, checked.profile)
        }
        return if (saved) outcome else DistilSave.NotSaved
    }

    private suspend fun dropCopy(): Boolean = lock.withLock { attempt("unreadable memory copy not deleted") { copy.drop() } }

    private suspend fun change(failure: String, edit: suspend (MemoryStore) -> MemoryStore): Boolean = lock.withLock {
        val before = writable(failure) ?: return@withLock false
        val replacing = shelf.value !is Shelf.Kept
        attempt(failure) { save(before, edit(before), replacing) }
    }

    private suspend fun save(before: MemoryStore, edited: MemoryStore, replacing: Boolean) = withContext(NonCancellable) {
        val next = MemoryAge.aged(edited, now())
        if (replacing || next != before) file.write(json.encodeToString(MemoryRecord.of(next)))
        shelf.value = Shelf.Kept(next)
    }

    private suspend fun writable(failure: String): MemoryStore? {
        if (shelf.value == Shelf.Unreadable) shelf.value = read()
        return when (val read = loaded()) {
            is Shelf.Kept -> read.store
            is Shelf.Damaged -> setAside(failure, read.text)
            Shelf.Unreadable, Shelf.Loading -> null.also { log.write("$failure: the memory file is unreadable") }
        }
    }

    private suspend fun setAside(failure: String, text: String): MemoryStore? {
        val kept = attempt("$failure: unreadable memory not set aside") { copy.keep(text) }
        if (kept) log.write("unreadable memory set aside and replaced")
        return if (kept) MemoryStore.Empty else null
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

    private suspend fun dropStaleCopy() {
        val keptAt = copy.keptAt() ?: return
        if (keptAt <= now() - UNREADABLE_COPY_KEPT_FOR) copy.drop()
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
            Shelf.Damaged(text)
        } catch (e: IllegalArgumentException) {
            log.write("memory unreadable: ${e.message}")
            Shelf.Damaged(text)
        }
    }
}
