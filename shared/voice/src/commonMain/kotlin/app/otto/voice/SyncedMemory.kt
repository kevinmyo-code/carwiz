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

    override fun editOutlivesDelete(key: PartKey): Boolean = true

    override suspend fun read(): KeptParts? {
        val names = carNames() ?: return null
        return book.readForSync()?.asParts(names)
    }

    override suspend fun update(arriving: Arriving, change: (KeptParts) -> PartsChange?): KeptParts? {
        val names = carNames() ?: return null
        return book.sync { kept, now -> kept.changed(names, now, arriving, change) }?.asParts(names)
    }

    override suspend fun remark(change: (SyncMarks?) -> SyncMarks?): Boolean = book.sync { kept, _ -> change(kept.marks)?.let(kept::remarked) } != null

    private suspend fun carNames(): CarNames? = try {
        cars.read()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("memory not synced: the garage was not read: ${e::class.simpleName}")
        null
    }
}

private fun KeptMemory.changed(names: CarNames, now: Instant, arriving: Arriving, change: (KeptParts) -> PartsChange?): KeptMemory? {
    val filed = copy(store = store.filedBy(names))
    val asked = change(filed.asParts(names)) ?: return null
    val left = filed.store.withoutParts(asked.remove::contains)
    val placed = left.placing(asked.put, names)
    val joined = if (keptInStep) placed else placed.bringing(left.withoutParts(arriving.synced).callsItSpeaksOf(), now)
    return copy(store = joined.underOwnRules(now), marks = asked.marks(placed.parts(names)))
}

private fun KeptMemory.asParts(names: CarNames) = KeptParts(store.parts(names), marks)
