package app.otto.gemini

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object GeminiTextEvents {
    fun of(event: JsonObject): List<ModelEvent> {
        event.errorCategory()?.let { throw GeminiFailed("model refused: $it") }
        event.blockReason()?.let { throw GeminiFailed("model blocked: $it") }
        return parts(event).mapNotNull(::eventOf) + listOfNotNull(finished(event))
    }

    fun callSignatures(event: JsonObject): List<String?> =
        parts(event).filter { it.obj("functionCall") != null }.map { it.text("thoughtSignature") }

    private fun candidate(event: JsonObject): JsonObject? = event.list("candidates").firstOrNull()

    private fun parts(event: JsonObject): List<JsonObject> = candidate(event)?.obj("content")?.list("parts").orEmpty()

    private fun finished(event: JsonObject): ModelEvent.Finished? =
        candidate(event)?.text("finishReason")?.let { ModelEvent.Finished(FINISHES[it] ?: ModelFinish.Other) }

    private fun eventOf(part: JsonObject): ModelEvent? {
        part.obj("functionCall")?.let { return toolCall(it) }
        if (part.flag("thought")) return null
        return part.text("text")?.let(ModelEvent::Text)
    }

    private fun toolCall(call: JsonObject): ModelEvent.ToolCall {
        val name = checkNotNull(call.text("name")) { "the model called a tool with no name" }
        return ModelEvent.ToolCall(name, toolArguments(call))
    }

    internal fun toolArguments(call: JsonObject): Map<String, String> = call.obj("args").orEmpty().filterValues { it !is JsonNull }
        .mapValues { (_, value) -> (value as? JsonPrimitive)?.content ?: value.toString() }

    private val FINISHES = mapOf(
        "STOP" to ModelFinish.Stop,
        "MAX_TOKENS" to ModelFinish.MaxTokens,
        "MALFORMED_FUNCTION_CALL" to ModelFinish.MalformedToolCall,
        "UNEXPECTED_TOOL_CALL" to ModelFinish.MalformedToolCall,
        "SAFETY" to ModelFinish.Blocked,
        "PROHIBITED_CONTENT" to ModelFinish.Blocked,
        "BLOCKLIST" to ModelFinish.Blocked,
        "SPII" to ModelFinish.Blocked,
        "RECITATION" to ModelFinish.Blocked,
    )
}
