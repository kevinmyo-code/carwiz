package app.otto.voice

import app.otto.sync.PartKey
import app.otto.sync.Parts

internal fun MemoryStore.removing(remove: Set<PartKey>): MemoryStore = copy(
    memories = memories.filterNot { it.id.partKey in remove },
    notes = notes.filterNot { noteKey(it.call) in remove },
    profile = profile.filterKeys { it.partKey !in remove },
    ledger = ledger - deletedCalls.filter { MemoryPart.DeletedCall(it).key in remove }.toSet(),
    forgotten = forgotten.filterNot { (item, at) -> MemoryPart.ForgottenItem(item, at).key in remove },
    emptiedAt = emptiedAt?.takeUnless { MemoryPart.ForgotEverything(it).key in remove },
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
}

private fun <T> List<T>.placing(item: T, name: (T) -> Any): List<T> =
    if (any { name(it) == name(item) }) map { if (name(it) == name(item)) item else it } else this + item
