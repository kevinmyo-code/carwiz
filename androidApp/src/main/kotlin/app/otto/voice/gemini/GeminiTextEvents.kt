package app.otto.voice.gemini

import app.otto.voice.ModelEvent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object GeminiTextEvents {
    fun of(event: JsonObject): List<ModelEvent> {
        event.errorCategory()?.let { throw GeminiFailed("model refused: $it") }
        event.blockReason()?.let { throw GeminiFailed("model blocked: $it") }
        return parts(event).mapNotNull(::eventOf)
    }

    fun signatures(event: JsonObject): Map<ModelEvent.ToolCall, String> = parts(event).mapNotNull { part ->
        val call = part.obj("functionCall") ?: return@mapNotNull null
        part.text("thoughtSignature")?.let { toolCall(call) to it }
    }.toMap()

    private fun parts(event: JsonObject): List<JsonObject> = event.list("candidates").firstOrNull()?.obj("content")?.list("parts").orEmpty()

    private fun eventOf(part: JsonObject): ModelEvent? {
        part.obj("functionCall")?.let { return toolCall(it) }
        if (part.flag("thought")) return null
        return part.text("text")?.let(ModelEvent::Text)
    }

    private fun toolCall(call: JsonObject): ModelEvent.ToolCall {
        val name = checkNotNull(call.text("name")) { "the model called a tool with no name" }
        val arguments = call.obj("args").orEmpty().mapValues { (_, value) -> (value as? JsonPrimitive)?.content ?: value.toString() }
        return ModelEvent.ToolCall(name, arguments)
    }
}
