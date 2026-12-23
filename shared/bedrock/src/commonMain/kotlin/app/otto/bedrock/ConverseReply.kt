package app.otto.bedrock

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelReplyReader
import app.otto.voice.ModelUsage
import app.otto.voice.ToolCallPieces
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

class ConverseReply : ModelReplyReader {
    private val calls = ToolCallPieces()
    private var stopped = false

    override var usage: ModelUsage? = null
        private set
    override var serverMs: Int? = null
        private set

    override fun take(chunk: ByteArray): List<ModelEvent> {
        val message = EventStreamDecoder.message(chunk)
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

    override fun end() {
        if (!stopped) throw BedrockFailed("the model's stream ended before messageStop")
    }

    private fun started(event: JsonObject): List<ModelEvent> {
        val toolUse = (event["start"] as? JsonObject)?.get("toolUse") as? JsonObject ?: return emptyList()
        calls.start(event.index(), toolUse.text("name") ?: throw BedrockFailed("the model started a tool call with no name"))
        return listOf(ModelEvent.ToolCallStarted)
    }

    private fun delta(event: JsonObject): List<ModelEvent> {
        val delta = event["delta"] as? JsonObject ?: return emptyList()
        ((delta["toolUse"] as? JsonObject)?.get("input") as? JsonPrimitive)?.contentOrNull?.let { piece ->
            if (!calls.add(event.index(), piece)) throw BedrockFailed("the model sent tool input for a block it never started")
        }
        return listOfNotNull(delta.text("text")?.let(ModelEvent::Text))
    }

    private fun stop(event: JsonObject): List<ModelEvent> {
        stopped = true
        return calls.finish(FINISHES[event.text("stopReason")] ?: ModelFinish.Other)
    }

    private fun metadata(event: JsonObject): List<ModelEvent> {
        (event["usage"] as? JsonObject)?.let { usage = BedrockUsage.of(it) }
        serverMs = ((event["metrics"] as? JsonObject)?.get("latencyMs") as? JsonPrimitive)?.intOrNull
        return emptyList()
    }

    private companion object {
        const val EVENT = "event"
        const val EXCEPTION = "exception"
        const val ERROR = "error"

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
