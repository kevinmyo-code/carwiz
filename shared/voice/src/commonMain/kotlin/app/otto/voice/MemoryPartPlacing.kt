package app.otto.voice

import app.otto.sync.PartKey
import app.otto.sync.Parts

internal fun MemoryStore.withoutParts(gone: (PartKey) -> Boolean): MemoryStore = copy(
    memories = memories.filterNot { gone(it.id.partKey) },
    notes = notes.filterNot { gone(noteKey(it.call)) },
    profile = profile.filterKeys { !gone(it.partKey) },
    ledger = ledger - deletedCalls.filter { gone(MemoryPart.DeletedCall(it).key) }.toSet(),
    forgotten = forgotten.filterNot { (item, at) -> gone(MemoryPart.ForgottenItem(item, at).key) },
    emptiedAt = emptiedAt?.takeUnless { gone(MemoryPart.ForgotEverything(it).key) },
    brought = brought.filterNot { (joined, calls) -> gone(MemoryPart.Brought(joined, calls).key) },
)

internal fun MemoryStore.placing(put: Parts, names: CarNames): MemoryStore {
    val here = parts(names)
    return put.filter { (key, body) -> here[key] != body }.mapNotNull { (key, body) -> readMemoryPart(key, body)?.filedBy(names) }.fold(this, MemoryStore::placing)
}

private fun MemoryStore.placing(part: MemoryPart): MemoryStore = when (part) {
    is MemoryPart.Fact -> copy(memories = memories.placing(part.memory, Remembered::id))
    is MemoryPart.Note -> copy(notes = notes.placing(part.note, CallNote::call))
    is MemoryPart.Trait -> copy(profile = profile + (part.trait.answer.slot to part.trait))
    is MemoryPart.DeletedCall -> skipped(part.call, MemoryStore.CALL_DELETED)
    is MemoryPart.ForgottenItem -> copy(forgotten = forgotten + (part.item to part.at))
    is MemoryPart.ForgotEverything -> copy(emptiedAt = part.at)
    is MemoryPart.Brought -> copy(brought = brought + (part.joined to part.calls))
}

private fun <T> List<T>.placing(item: T, name: (T) -> Any): List<T> =
    if (any { name(it) == name(item) }) map { if (name(it) == name(item)) item else it } else this + item
