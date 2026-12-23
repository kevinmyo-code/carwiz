package app.otto.bedrock

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLinkRefused
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

class ConverseReply {
    private val calls = mutableMapOf<Int, PartialCall>()
    private var stopped = false

    var usage: ConverseUsage? = null
        private set
    var serverMs: Int? = null
        private set

    fun take(message: EventMessage): List<ModelEvent> {
        when (message.messageType) {
            EVENT -> Unit
            EXCEPTION -> throw BedrockFailed("model refused: ${message.exceptionType ?: "exception"}: ${message.payload.decodeToString().take(ModelLinkRefused.BODY_CHARS)}")
            ERROR -> throw BedrockFailed("model refused: ${message.headers[EventMessage.ERROR_CODE] ?: "error"}: ${message.headers[EventMessage.ERROR_MESSAGE].orEmpty()}")
            else -> throw BedrockFailed("event stream message has type ${message.messageType}")
        }
        val event = Json.parseToJsonElement(message.payload.decodeToString()).jsonObject
        return when (message.eventType) {
            "contentBlockStart" -> started(event)
            "contentBlockDelta" -> delta(event)
            "messageStop" -> stop(event)
            "metadata" -> metadata(event)
            else -> emptyList()
        }
    }

    fun end() {
        if (!stopped) throw BedrockFailed("the model's stream ended before messageStop")
    }

    private fun started(event: JsonObject): List<ModelEvent> {
        val toolUse = (event["start"] as? JsonObject)?.get("toolUse") as? JsonObject ?: return emptyList()
        calls[event.index()] = PartialCall(toolUse.text("name") ?: throw BedrockFailed("the model started a tool call with no name"))
        return listOf(ModelEvent.ToolCallStarted)
    }

    private fun delta(event: JsonObject): List<ModelEvent> {
        val delta = event["delta"] as? JsonObject ?: return emptyList()
        ((delta["toolUse"] as? JsonObject)?.get("input") as? JsonPrimitive)?.contentOrNull?.let { piece ->
            (calls[event.index()] ?: throw BedrockFailed("the model sent tool input for a block it never started")).input.append(piece)
        }
        return listOfNotNull(delta.text("text")?.let(ModelEvent::Text))
    }

    private fun stop(event: JsonObject): List<ModelEvent> {
        stopped = true
        val parsed = calls.entries.sortedBy { it.key }.map { it.value.parsed() }
        calls.clear()
        val made = parsed.filterNotNull()
        val finish = if (made.size < parsed.size) ModelFinish.MalformedToolCall else FINISHES[event.text("stopReason")] ?: ModelFinish.Other
        return made + ModelEvent.Finished(finish)
    }

    private fun metadata(event: JsonObject): List<ModelEvent> {
        (event["usage"] as? JsonObject)?.let { usage = ConverseUsage.of(it) }
        serverMs = ((event["metrics"] as? JsonObject)?.get("latencyMs") as? JsonPrimitive)?.intOrNull
        return emptyList()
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
        const val EVENT = "event"
        const val EXCEPTION = "exception"
        const val ERROR = "error"
        const val EMPTY_INPUT = "{}"

        val FINISHES = mapOf(
            "end_turn" to ModelFinish.Stop,
            "tool_use" to ModelFinish.Stop,
            "stop_sequence" to ModelFinish.Stop,
            "max_tokens" to ModelFinish.MaxTokens,
            "guardrail_intervened" to ModelFinish.Blocked,
            "content_filtered" to ModelFinish.Blocked,
        )

        fun JsonObject.index(): Int = (get("contentBlockIndex") as? JsonPrimitive)?.intOrNull ?: throw BedrockFailed("the model sent a block with no contentBlockIndex")

        fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() }
    }
}
