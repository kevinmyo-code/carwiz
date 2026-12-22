package app.otto.voice

import kotlin.time.Instant

internal fun MemoryStore.callsItSpeaksOf(): Set<Instant> =
    memories.flatMap { it.sources }.toSet() + notes.map { it.call } + profile.values.map { it.learned } + ledger.filterValues { it.unread }.keys

internal fun MemoryStore.bringing(calls: Set<Instant>, now: Instant): MemoryStore =
    if (calls.isEmpty()) this else copy(brought = brought + (now.wholeMilliseconds() to calls))

internal fun MemoryStore.isEmptied(call: Instant): Boolean = emptiedAt?.let { isForgotten(call, it) } == true

internal fun MemoryStore.isForgotten(call: Instant, at: Instant): Boolean = call <= at && brought.none { (joined, calls) -> joined >= at && call in calls }

internal fun Instant.wholeMilliseconds(): Instant = Instant.fromEpochMilliseconds(toEpochMilliseconds())
