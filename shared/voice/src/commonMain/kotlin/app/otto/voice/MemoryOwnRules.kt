package app.otto.voice

import kotlin.time.Instant

internal fun MemoryStore.underOwnRules(now: Instant): MemoryStore {
    val deleted = ledger.filterValues { it == DistillState.Skipped(MemoryStore.CALL_DELETED) }.keys
    val aged = MemoryAge.aged(deleted.fold(this, MemoryStore::forgotCall), now)
    return aged.copy(memories = MemoryCaps.within(aged.memories))
}
