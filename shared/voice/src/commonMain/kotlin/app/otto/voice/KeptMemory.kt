package app.otto.voice

import app.otto.sync.SyncMarks
import kotlin.time.Instant

internal data class KeptMemory(val store: MemoryStore, val marks: SyncMarks? = null, val undoable: Set<Forgotten> = emptySet()) {
    val keptInStep: Boolean get() = marks != null && !marks.signedOut

    fun forgot(item: MemoryItem, now: Instant): KeptMemory {
        val taken = store.taken(item) ?: return this
        return copy(store = if (keptInStep) store.forgot(item, now.wholeMilliseconds()) else store.without(item), undoable = undoable + taken)
    }

    fun restored(item: Forgotten): KeptMemory = if (item in undoable) copy(store = store.restored(item)) else this

    fun emptied(now: Instant): KeptMemory = if (keptInStep) copy(store = store.copy(emptiedAt = now.wholeMilliseconds(), brought = emptyMap())) else this

    fun remarked(next: SyncMarks): KeptMemory =
        if (next.account == marks?.account) copy(marks = next) else KeptMemory(store.copy(forgotten = emptyMap(), emptiedAt = null, brought = emptyMap()), next, undoable)

    fun tidiedAt(now: Instant): KeptMemory = copy(store = if (keptInStep) store.withEachFactOnce() else store.underOwnRules(now))

    companion object {
        val Empty = KeptMemory(MemoryStore.Empty)
    }
}
