package app.otto.bedrock

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

class ChatReply {
    private val calls = mutableMapOf<Int, PartialCall>()

    var usage: ChatUsage? = null
        private set

    fun take(chunk: JsonObject): List<ModelEvent> {
        (chunk["error"] as? JsonObject)?.let { throw BedrockFailed("model refused: ${it.text("message") ?: it.text("code") ?: "no reason"}") }
        (chunk["usage"] as? JsonObject)?.let { usage = ChatUsage.of(it) }
        val choice = (chunk["choices"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return emptyList()
        val delta = choice["delta"] as? JsonObject
        val events = listOfNotNull(delta?.text("content")?.let(ModelEvent::Text))
        (delta?.get("tool_calls") as? JsonArray).orEmpty().filterIsInstance<JsonObject>().forEach(::addCallPiece)
        val finish = choice.text("finish_reason") ?: return events
        return events + finished(FINISHES[finish] ?: ModelFinish.Other)
    }

    fun end(): List<ModelEvent> = if (calls.isEmpty()) emptyList() else finished(finish = null)

    private fun addCallPiece(piece: JsonObject) {
        val index = (piece["index"] as? JsonPrimitive)?.intOrNull ?: calls.size
        val call = calls.getOrPut(index, ::PartialCall)
        val function = piece["function"] as? JsonObject ?: return
        function.text("name")?.let { call.name = it }
        function.text("arguments")?.let { call.arguments.append(it) }
    }

    private fun finished(finish: ModelFinish?): List<ModelEvent> {
        val parsed = calls.entries.sortedBy { it.key }.map { it.value.parsed() }
        calls.clear()
        val made = parsed.filterNotNull()
        val malformed = made.size < parsed.size
        return made + listOfNotNull(if (malformed) ModelEvent.Finished(ModelFinish.MalformedToolCall) else finish?.let(ModelEvent::Finished))
    }

    private class PartialCall {
        var name: String? = null
        val arguments = StringBuilder()

        fun parsed(): ModelEvent.ToolCall? {
            val named = name ?: return null
            val text = arguments.toString().ifBlank { EMPTY_ARGUMENTS }
            val fields = try {
                Json.parseToJsonElement(text) as? JsonObject
            } catch (unreadable: SerializationException) {
                null
            } ?: return null
            return ModelEvent.ToolCall(named, fields.filterValues { it !is JsonNull }.mapValues { (_, value) -> (value as? JsonPrimitive)?.content ?: value.toString() })
        }
    }

    private companion object {
        const val EMPTY_ARGUMENTS = "{}"

        val FINISHES = mapOf(
            "stop" to ModelFinish.Stop,
            "tool_calls" to ModelFinish.Stop,
            "length" to ModelFinish.MaxTokens,
            "content_filter" to ModelFinish.Blocked,
        )

        fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() }
    }
}
