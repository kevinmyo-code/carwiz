package app.otto.voice

import app.otto.sync.PartKey
import kotlinx.serialization.json.JsonElement

internal fun mergedMemoryPart(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? {
    val old = readMemoryPart(key, older) ?: return null
    val new = readMemoryPart(key, newer) ?: return null
    return when (new) {
        is MemoryPart.Fact if old is MemoryPart.Fact && old.memory.kind == new.memory.kind -> MemoryPart.Fact(MemoryHistory.joined(old.memory, new.memory)).body()
        is MemoryPart.Trait if old is MemoryPart.Trait && old.trait.learned > new.trait.learned -> older
        is MemoryPart.Fact, is MemoryPart.Note, is MemoryPart.Trait -> newer
    }
}
