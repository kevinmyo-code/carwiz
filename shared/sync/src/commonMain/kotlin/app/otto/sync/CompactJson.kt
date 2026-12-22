package app.otto.sync

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun JsonElement.compact(): String = keysSorted().toString()

internal fun PartKey.compact(): String = JsonArray(names.map(::JsonPrimitive)).toString()

private fun JsonElement.keysSorted(): JsonElement = when (this) {
    is JsonObject -> JsonObject(entries.sortedBy { it.key }.associate { (name, value) -> name to value.keysSorted() })
    is JsonArray -> JsonArray(map { it.keysSorted() })
    is JsonPrimitive -> this
}
