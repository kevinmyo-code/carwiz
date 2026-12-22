package app.otto.voice

import app.otto.sync.Parts
import kotlin.time.Instant
import kotlinx.serialization.json.JsonElement

internal fun MemoryStore.parts(names: CarNames): Parts {
    val named = asOnAccount(names)
    val parts = named.memories.map(MemoryPart::Fact) + named.notes.map(MemoryPart::Note) + named.profile.values.map(MemoryPart::Trait)
    return (parts + whatTheUserForgot()).associate { it.key to it.body() }
}

private fun MemoryStore.whatTheUserForgot(): List<MemoryPart> =
    deletedCalls.filterNot { emptiedAt != null && it <= emptiedAt }.map(MemoryPart::DeletedCall) +
        forgotten.map { (item, at) -> MemoryPart.ForgottenItem(item, at) } +
        listOfNotNull(emptiedAt?.let(MemoryPart::ForgotEverything))

internal fun MemoryPart.body(): JsonElement = when (this) {
    is MemoryPart.Fact -> memoryJson.encodeToJsonElement(RememberedRecord.serializer(), RememberedRecord.of(memory).withWordingsByCall())
    is MemoryPart.Note -> memoryJson.encodeToJsonElement(CallNoteRecord.serializer(), CallNoteRecord.of(note))
    is MemoryPart.Trait -> memoryJson.encodeToJsonElement(ProfileRecord.serializer(), ProfileRecord.of(trait))
    is MemoryPart.DeletedCall -> memoryJson.encodeToJsonElement(DeletedCallRecord.serializer(), DeletedCallRecord())
    is MemoryPart.ForgottenItem -> forgottenAt(at)
    is MemoryPart.ForgotEverything -> forgottenAt(at)
}

private fun forgottenAt(at: Instant): JsonElement = memoryJson.encodeToJsonElement(ForgottenAtRecord.serializer(), ForgottenAtRecord(at.toEpochMilliseconds()))

private fun RememberedRecord.withWordingsByCall(): RememberedRecord = copy(wordings = wordings.sortedBy { it.callMs })
