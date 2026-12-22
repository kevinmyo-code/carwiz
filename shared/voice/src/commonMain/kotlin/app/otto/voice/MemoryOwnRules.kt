package app.otto.voice

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private val MOST_AHEAD = 1.days

internal fun MemoryStore.underOwnRules(now: Instant): MemoryStore {
    val told = withoutTimesAheadOf(now).withoutWhatWasEmptied().withoutDeletedCalls().withoutForgottenItems()
    val joined = MemoryAge.aged(MemoryAge.aged(told, now).withEachFactOnce(), now)
    return joined.copy(memories = MemoryCaps.within(joined.memories))
}

internal fun MemoryStore.withEachFactOnce(): MemoryStore {
    val same = memories.groupBy { Triple(it.kind, it.car, MemoryGate.plainWords(it.text)) }.values
    return if (same.size == memories.size) this else copy(memories = same.map { it.singleOrNull() ?: MemoryHistory.asOne(it) })
}

private fun MemoryStore.withoutTimesAheadOf(now: Instant): MemoryStore {
    val latest = now + MOST_AHEAD
    return copy(forgotten = forgotten.filterValues { it <= latest }, emptiedAt = emptiedAt?.takeIf { it <= latest })
}

private fun MemoryStore.withoutWhatWasEmptied(): MemoryStore {
    val at = emptiedAt ?: return this
    return withoutCalls { it <= at }.copy(
        ledger = ledger.mapValues { (call, state) -> if (call <= at && state.unread) DistillState.Skipped(MemoryStore.FORGOTTEN) else state },
        forgotten = forgotten.filterValues { it > at },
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

private fun Instant.isForgottenAs(item: MemoryItem, store: MemoryStore): Boolean = store.forgotten[item]?.let { this <= it } == true
