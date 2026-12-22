package app.otto.voice

import app.otto.sync.PartKey
import kotlinx.serialization.json.JsonElement

internal fun mergedMemoryPart(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? {
    val old = readMemoryPart(key, older) ?: return null
    val new = readMemoryPart(key, newer) ?: return null
    return when (new) {
        is MemoryPart.Fact if old is MemoryPart.Fact && old.memory.kind == new.memory.kind -> MemoryPart.Fact(MemoryHistory.joined(old.memory, new.memory)).body()
        is MemoryPart.Trait if old is MemoryPart.Trait && old.trait.learned > new.trait.learned -> older
        is MemoryPart.ForgottenItem if old is MemoryPart.ForgottenItem && old.at > new.at -> older
        is MemoryPart.ForgotEverything if old is MemoryPart.ForgotEverything && old.at > new.at -> older
        is MemoryPart.Brought if old is MemoryPart.Brought -> new.copy(calls = new.calls + old.calls).body()
        is MemoryPart.Fact, is MemoryPart.Note, is MemoryPart.Trait, is MemoryPart.DeletedCall, is MemoryPart.ForgottenItem, is MemoryPart.ForgotEverything, is MemoryPart.Brought -> newer
    }
}
