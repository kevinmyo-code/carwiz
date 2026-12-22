package app.otto.voice

import app.otto.sync.Arriving
import app.otto.sync.KeptParts
import app.otto.sync.PartKey
import app.otto.sync.PartsChange
import app.otto.sync.StoreName
import app.otto.sync.SyncMarks
import app.otto.sync.SyncedStore
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonElement

class SyncedMemory(private val book: MemoryBook, private val cars: AccountCars, private val log: VoiceLog) : SyncedStore {
    override val name = StoreName.Memory

    override val edits: Flow<Unit> = book.shown.filterIsInstance<MemoryShelf.Kept>().map { }

    override fun ownerOf(key: PartKey): PartKey? = null

    override fun merge(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? = mergedMemoryPart(key, older, newer)

    override suspend fun read(): KeptParts? {
        val names = carNames() ?: return null
        return book.readForSync()?.let { KeptParts(it.store.parts(names), it.marks) }
    }

    override suspend fun update(arriving: Arriving, change: (KeptParts) -> PartsChange?): Boolean {
        val names = carNames() ?: return false
        return book.sync { kept, now -> kept.changed(names, now, change) }
    }

    override suspend fun remark(change: (SyncMarks?) -> SyncMarks?): Boolean = book.sync { kept, _ -> change(kept.marks)?.let { kept.copy(marks = it) } }

    private suspend fun carNames(): CarNames? = try {
        cars.read()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("memory not synced: the garage was not read: ${e::class.simpleName}")
        null
    }
}

private fun KeptMemory.changed(names: CarNames, now: Instant, change: (KeptParts) -> PartsChange?): KeptMemory? {
    val filed = store.filedBy(names)
    val asked = change(KeptParts(filed.parts(names), marks)) ?: return null
    val placed = filed.removing(asked.remove).placing(asked.put, names)
    return copy(store = placed.underOwnRules(now), marks = asked.marks(placed.parts(names)))
}
