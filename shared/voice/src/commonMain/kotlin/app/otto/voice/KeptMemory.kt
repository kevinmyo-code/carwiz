package app.otto.voice

import app.otto.sync.SyncMarks
import kotlin.time.Instant

internal data class KeptMemory(val store: MemoryStore, val marks: SyncMarks? = null, val undoable: Set<Forgotten> = emptySet()) {
    fun forgot(item: MemoryItem): KeptMemory = copy(store = store.forgot(item), undoable = undoable + setOfNotNull(store.taken(item)))

    fun restored(item: Forgotten): KeptMemory = if (item in undoable) copy(store = store.restored(item)) else this

    fun agedAt(now: Instant): KeptMemory = copy(store = MemoryAge.aged(store, now))

    companion object {
        val Empty = KeptMemory(MemoryStore.Empty)
    }
}
