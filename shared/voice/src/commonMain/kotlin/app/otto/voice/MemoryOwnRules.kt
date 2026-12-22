package app.otto.voice

import kotlin.time.Instant

internal fun MemoryStore.underOwnRules(now: Instant): MemoryStore {
    val told = withNoTimeAheadOf(now).withoutWhatWasEmptied().withoutDeletedCalls().withoutForgottenItems()
    val joined = MemoryAge.aged(MemoryAge.aged(told, now).withEachFactOnce(), now)
    return joined.copy(memories = MemoryCaps.within(joined.memories))
}

internal fun MemoryStore.withEachFactOnce(): MemoryStore {
    val same = memories.groupBy { Triple(it.kind, it.car, MemoryGate.plainWords(it.text)) }.values
    return if (same.size == memories.size) this else copy(memories = same.map { it.singleOrNull() ?: MemoryHistory.asOne(it) })
}

private fun MemoryStore.withNoTimeAheadOf(now: Instant): MemoryStore {
    val latest = now.wholeMilliseconds()
    return copy(forgotten = forgotten.mapValues { minOf(it.value, latest) }, emptiedAt = emptiedAt?.let { minOf(it, latest) })
}

private fun MemoryStore.withoutWhatWasEmptied(): MemoryStore {
    val at = emptiedAt ?: return this
    return withoutCalls(this::isEmptied).copy(
        ledger = ledger.mapValues { (call, state) -> if (state.unread && isEmptied(call)) DistillState.Skipped(MemoryStore.FORGOTTEN) else state },
        forgotten = forgotten.filterValues { it > at },
        brought = brought.filterKeys { it >= at },
    )
}

private fun MemoryStore.withoutDeletedCalls(): MemoryStore = withoutCalls(deletedCalls::contains)

private fun MemoryStore.withoutCalls(gone: (Instant) -> Boolean): MemoryStore = copy(
    memories = memories.mapNotNull { MemoryHistory.withoutCalls(it, gone) },
    notes = notes.filterNot { gone(it.call) },
    profile = profile.filterValues { !gone(it.learned) },
)

private fun MemoryStore.withoutForgottenItems(): MemoryStore = copy(
    memories = memories.mapNotNull { memory -> MemoryHistory.withoutCalls(memory) { it.isForgottenAs(MemoryItem.Learned(memory.id), this) } },
    notes = notes.filterNot { MemoryItem.Note(it.call) in forgotten },
    profile = profile.filterNot { (slot, trait) -> trait.learned.isForgottenAs(MemoryItem.Profile(slot), this) },
)

private fun Instant.isForgottenAs(item: MemoryItem, store: MemoryStore): Boolean = store.forgotten[item]?.let { store.isForgotten(this, it) } == true
