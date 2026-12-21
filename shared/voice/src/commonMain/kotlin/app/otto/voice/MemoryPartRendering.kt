package app.otto.voice

import app.otto.sync.Parts
import kotlinx.serialization.json.JsonElement

internal fun MemoryStore.parts(names: CarNames): Parts {
    val named = asOnAccount(names)
    val parts = named.memories.map(MemoryPart::Fact) + named.notes.map(MemoryPart::Note) + named.profile.values.map(MemoryPart::Trait)
    return parts.associate { it.key to it.body() }
}

internal fun MemoryPart.body(): JsonElement = when (this) {
    is MemoryPart.Fact -> memoryJson.encodeToJsonElement(RememberedRecord.serializer(), RememberedRecord.of(memory).withWordingsByCall())
    is MemoryPart.Note -> memoryJson.encodeToJsonElement(CallNoteRecord.serializer(), CallNoteRecord.of(note))
    is MemoryPart.Trait -> memoryJson.encodeToJsonElement(ProfileRecord.serializer(), ProfileRecord.of(trait))
}

private fun RememberedRecord.withWordingsByCall(): RememberedRecord = copy(wordings = wordings.sortedBy { it.callMs })
