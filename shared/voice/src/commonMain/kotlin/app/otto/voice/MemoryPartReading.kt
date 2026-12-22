package app.otto.voice

import app.otto.sync.PartKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun readMemoryPart(key: PartKey, body: JsonElement): MemoryPart? = try {
    when (key.memoryKind) {
        MemoryPartKind.Fact -> body.whole(RememberedRecord.serializer()) { MemoryPart.Fact(it.remembered()) }?.takeIf { it.memory.hasOneWordingPerCall() }
        MemoryPartKind.Note -> body.whole(CallNoteRecord.serializer()) { MemoryPart.Note(it.note()) }
        MemoryPartKind.Trait -> body.whole(ProfileRecord.serializer()) { MemoryPart.Trait(it.trait()) }
        MemoryPartKind.DeletedCall -> body.whole(DeletedCallRecord.serializer()) { key.names.getOrNull(1)?.let(::callNamed)?.let(MemoryPart::DeletedCall) }
        MemoryPartKind.ForgottenItem -> body.whole(ForgottenAtRecord.serializer()) { record -> memoryItem(key.names.drop(1))?.let { MemoryPart.ForgottenItem(it, record.at()) } }
        MemoryPartKind.ForgotEverything -> body.whole(ForgottenAtRecord.serializer()) { MemoryPart.ForgotEverything(it.at()) }
        MemoryPartKind.Brought -> body.whole(BroughtRecord.serializer()) { record -> key.names.getOrNull(1)?.let(::callNamed)?.let { MemoryPart.Brought(it, record.calls()) } }
        null -> null
    }?.takeIf { it.key == key }
} catch (_: IllegalArgumentException) {
    null
}

private fun <R, P : MemoryPart> JsonElement.whole(serializer: KSerializer<R>, part: (R) -> P?): P? {
    val record = memoryJson.decodeFromJsonElement(serializer, this)
    return part(record)?.takeIf { it.body() == memoryJson.encodeToJsonElement(serializer, record) && holds(it.body()) }
}

private fun JsonElement.holds(written: JsonElement): Boolean = when (written) {
    is JsonObject -> this is JsonObject && written.all { (name, value) -> this[name]?.holds(value) == true }
    is JsonArray -> this is JsonArray && size == written.size && indices.all { this[it].holds(written[it]) }
    is JsonPrimitive -> this == written
}

private fun Remembered.hasOneWordingPerCall(): Boolean = wordings.distinctBy { it.call }.size == wordings.size
