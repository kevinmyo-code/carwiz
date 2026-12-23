package app.otto.voice

import app.otto.model.CarId
import app.otto.sync.SyncMarks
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class MemoryBook(private val file: MemoryFile, private val copy: UnreadableCopy, private val now: () -> Instant, private val log: VoiceLog) {
    private sealed interface Shelf {
        data object Loading : Shelf

        data class Kept(val memory: KeptMemory) : Shelf

        data class Damaged(val text: String) : Shelf

        data object Unreadable : Shelf
    }

    private val lock = Mutex()
    private val shelf = MutableStateFlow<Shelf>(Shelf.Loading)

    val shown: Flow<MemoryShelf> = shelf.map { read ->
        when (read) {
            Shelf.Loading -> MemoryShelf.Loading
            is Shelf.Kept -> MemoryShelf.Kept(read.memory.store.underOwnRules(now()))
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
        is Shelf.Kept -> now().let { RecallSlice.of(read.memory.store.underOwnRules(it), it) }
        is Shelf.Damaged, Shelf.Unreadable, Shelf.Loading -> Recall.Unreadable
    }

    suspend fun kept(): MemoryStore? = lock.withLock { (loaded() as? Shelf.Kept)?.memory?.store?.underOwnRules(now()) }

    internal suspend fun readForSync(): KeptMemory? = lock.withLock { openable("memory not read for sync") }

    internal suspend fun sync(change: (KeptMemory, Instant) -> KeptMemory?): KeptMemory? = lock.withLock {
        val failure = "sync of the memory not saved"
        val before = openable(failure) ?: return@withLock null
        val next = change(before, now()) ?: return@withLock null
        next.takeIf { writable(failure) != null && attempt(failure) { save(before, next, replacing = shelf.value !is Shelf.Kept) } }
    }

    suspend fun track(call: PastCall): Boolean = change("call not tracked") { it.tracked(call) }

    suspend fun skipped(call: Instant, reason: String): Boolean = change("skip not saved") { it.skipped(call, reason) }

    suspend fun skippedPending(reason: String): Boolean = lock.withLock {
        val memory = (opened() as? Shelf.Kept)?.memory ?: return@withLock false.also { log.write("pending calls not skipped: the memory file is unreadable") }
        attempt("skip of pending calls not saved") { save(memory, memory.copy(store = memory.store.skippedPending(reason)), replacing = false) }
    }

    suspend fun forgetCall(call: Instant): Boolean = change("deleted call not forgotten") { if (shelf.value == Shelf.Kept(KeptMemory.Empty)) it else it.forgotCall(call) }

    suspend fun forgetAllCalls(): Boolean = empty("deleted calls not forgotten", MemoryStore::forgotAllCalls)

    suspend fun forgetCar(car: CarId): Boolean = change("deleted car not forgotten") { it.forgotCar(car) }

    suspend fun learn(text: String, car: CarId?, carKnown: suspend (CarId) -> Boolean): HandMemory = byHand { store, shown ->
        if (car != null && !carKnown(car)) HandEdit.Refused(HandMemory.Failed) else store.learnedByHand(text, car, shown, now())
    }

    suspend fun answer(answer: ProfileAnswer): HandMemory = byHand { store, _ -> store.answeredByHand(answer, now()) }

    private suspend fun byHand(edit: suspend (store: MemoryStore, shown: MemoryStore) -> HandEdit): HandMemory {
        var refused: HandMemory? = null
        val saved = change("memory added by hand not saved") { store ->
            when (val edited = edit(store, store.underOwnRules(now()))) {
                is HandEdit.Made -> edited.store
                is HandEdit.Refused -> store.also { refused = edited.end }
            }
        }
        return refused ?: if (saved) HandMemory.Saved else HandMemory.Failed
    }

    suspend fun forget(item: MemoryItem): Forgetting {
        var taken: Forgotten? = null
        val saved = edit("memory not forgotten") { memory ->
            taken = memory.store.taken(item)
            memory.forgot(item, now())
        }
        return when {
            !saved -> Forgetting.Failed
            else -> taken?.let(Forgetting::Forgot) ?: Forgetting.NothingThere
        }
    }

    suspend fun restore(item: Forgotten, carKnown: suspend (CarId) -> Boolean): Boolean = edit("forgotten memory not put back") { memory ->
        val car = when (item) {
            is Forgotten.Learned -> item.memory.car
            is Forgotten.Note -> item.note.car
            is Forgotten.Profile -> null
        }
        if (car != null && !carKnown(car)) memory else memory.restored(item)
    }

    suspend fun forgetEverything(): Boolean = empty("memory not forgotten", MemoryStore::forgotEverything)

    suspend fun wipe(): Boolean = lock.withLock {
        attempt("memory not wiped") {
            file.delete()
            copy.drop()
            shelf.value = Shelf.Kept(KeptMemory.Empty)
        }
    }

    suspend fun failed(call: Instant, reason: String): Boolean = change("failed distil not saved") { it.failed(call, reason) }

    suspend fun distilled(call: PastCall, changes: Distilled.Changes, carKnown: suspend (CarId) -> Boolean): DistilSave {
        var outcome: DistilSave = DistilSave.NoLongerPending
        val saved = change("distil not saved") { store ->
            val shown = store.underOwnRules(now())
            if (shown.ledger[call.started] !is DistillState.Pending) return@change store
            val car = call.carId
            if (car != null && !carKnown(car)) {
                outcome = DistilSave.CarGone
                return@change store.skipped(call.started, MemoryStore.CAR_DELETED)
            }
            val checked = MemoryGate.check(changes, shown.knownFor(car), car)
            outcome = DistilSave.Kept(checked)
            store.distilled(call, checked.kept, checked.note, checked.profile)
        }
        return if (saved) outcome else DistilSave.NotSaved
    }

    private suspend fun empty(failure: String, emptied: (MemoryStore) -> MemoryStore): Boolean =
        edit(failure) { KeptMemory(emptied(it.store), marksOnFile()).emptied(now()) } && dropCopy()

    private suspend fun dropCopy(): Boolean = lock.withLock { attempt("unreadable memory copy not deleted") { copy.drop() } }

    private suspend fun change(failure: String, change: suspend (MemoryStore) -> MemoryStore): Boolean = edit(failure) { it.copy(store = change(it.store)) }

    private suspend fun edit(failure: String, edit: suspend (KeptMemory) -> KeptMemory): Boolean = lock.withLock {
        val before = writable(failure) ?: return@withLock false
        val replacing = shelf.value !is Shelf.Kept
        attempt(failure) { save(before, edit(before), replacing) }
    }

    private suspend fun save(before: KeptMemory, edited: KeptMemory, replacing: Boolean) = withContext(NonCancellable) {
        val next = edited.tidiedAt(now())
        if (replacing || next.store != before.store || next.marks != before.marks) file.write(memoryJson.encodeToString(MemoryRecord.of(next.store, next.marks)))
        shelf.value = Shelf.Kept(next)
    }

    private suspend fun writable(failure: String): KeptMemory? {
        val damaged = opened() as? Shelf.Damaged
        return if (damaged == null || setAside(failure, damaged.text)) openable(failure) else null
    }

    private suspend fun openable(failure: String): KeptMemory? = when (val read = opened()) {
        is Shelf.Kept -> read.memory
        is Shelf.Damaged -> KeptMemory.Empty
        Shelf.Unreadable, Shelf.Loading -> null.also { log.write("$failure: the memory file is unreadable") }
    }

    private suspend fun setAside(failure: String, text: String): Boolean =
        attempt("$failure: unreadable memory not set aside") { copy.keep(text) }.also { kept -> if (kept) log.write("unreadable memory set aside and replaced") }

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

    private suspend fun opened(): Shelf {
        if (loaded() == Shelf.Unreadable) shelf.value = read()
        return shelf.value
    }

    private suspend fun read(): Shelf {
        val text = try {
            file.read() ?: return Shelf.Kept(KeptMemory.Empty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("memory not read: $e")
            return Shelf.Unreadable
        }
        return try {
            val record = memoryJson.decodeFromString<MemoryRecord>(text)
            Shelf.Kept(KeptMemory(record.store(), record.sync?.let { marks(it) ?: ownerAlone(it) }))
        } catch (e: IllegalArgumentException) {
            log.write("memory unreadable: ${e::class.simpleName}")
            Shelf.Damaged(text)
        }
    }

    private fun marksOnFile(): SyncMarks? = when (val read = shelf.value) {
        is Shelf.Kept -> read.memory.marks
        is Shelf.Damaged -> marksIn(read.text)
        Shelf.Unreadable, Shelf.Loading -> null
    }

    private fun marksIn(damaged: String): SyncMarks? = try {
        (memoryJson.parseToJsonElement(damaged) as? JsonObject)?.get(MemoryRecord::sync.name)?.let(::marks)
    } catch (_: SerializationException) {
        null
    }

    private fun marks(saved: JsonElement): SyncMarks? = try {
        memoryJson.decodeFromJsonElement(SyncMarks.serializer(), saved)
    } catch (_: IllegalArgumentException) {
        log.write("unreadable sync marks of the memory dropped")
        null
    }

    private fun ownerAlone(unreadableMarks: JsonElement): SyncMarks {
        val account = (unreadableMarks as? JsonObject)?.get(SyncMarks::account.name) as? JsonPrimitive
        return if (account?.isString == true && account.content.isNotEmpty()) SyncMarks(account.content) else SyncMarks.OwnerUnknown
    }
}
