package app.otto.voice

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class ToolCallPieces {
    private val calls = mutableMapOf<Int, PartialCall>()

    fun start(block: Int, name: String) {
        calls[block] = PartialCall(name)
    }

    fun add(block: Int, piece: String): Boolean {
        val call = calls[block] ?: return false
        call.input.append(piece)
        return true
    }

    fun finish(reason: ModelFinish): List<ModelEvent> {
        val parsed = calls.entries.sortedBy { it.key }.map { it.value.parsed() }
        calls.clear()
        val made = parsed.filterNotNull()
        return made + ModelEvent.Finished(if (made.size < parsed.size) ModelFinish.MalformedToolCall else reason)
    }

    private class PartialCall(val name: String) {
        val input = StringBuilder()

        fun parsed(): ModelEvent.ToolCall? {
            val fields = try {
                Json.parseToJsonElement(input.toString().ifBlank { EMPTY_INPUT }) as? JsonObject
            } catch (unreadable: SerializationException) {
                null
            } ?: return null
            return ModelEvent.ToolCall(name, fields.filterValues { it !is JsonNull }.mapValues { (_, value) -> (value as? JsonPrimitive)?.content ?: value.toString() })
        }
    }

    private companion object {
        const val EMPTY_INPUT = "{}"
    }
}
