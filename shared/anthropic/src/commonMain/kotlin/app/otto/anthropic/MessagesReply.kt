package app.otto.anthropic

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelReplyReader
import app.otto.voice.ModelUsage
import app.otto.voice.ToolCallPieces
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

class MessagesReply : ModelReplyReader {
    private val calls = ToolCallPieces()
    private var stopReason: String? = null
    private var stopped = false

    override var usage: ModelUsage? = null
        private set
    override val serverMs: Int? = null

    override fun take(chunk: ByteArray): List<ModelEvent> {
        val data = ServerSentEvents.data(chunk).ifEmpty { return emptyList() }
        val event = read(data)
        return when (event.text("type")) {
            "message_start" -> begun(event)
            "content_block_start" -> blockStarted(event)
            "content_block_delta" -> delta(event)
            "message_delta" -> ending(event)
            "message_stop" -> stop()
            "error" -> throw failure(event)
            else -> emptyList()
        }
    }

    override fun end() {
        if (!stopped) throw AnthropicFailed("the model's reply ended before message_stop")
    }

    private fun read(data: String): JsonObject = try {
        Json.parseToJsonElement(data) as? JsonObject
    } catch (unreadable: SerializationException) {
        null
    } ?: throw AnthropicFailed("the model sent an event that is not a JSON object")

    private fun begun(event: JsonObject): List<ModelEvent> {
        event.child("message")?.child("usage")?.let { usage = AnthropicUsage.atStart(it) }
        return emptyList()
    }

    private fun blockStarted(event: JsonObject): List<ModelEvent> {
        val block = event.child("content_block")?.takeIf { it.text("type") == "tool_use" } ?: return emptyList()
        calls.start(event.index(), block.text("name") ?: throw AnthropicFailed("the model started a tool call with no name"))
        return listOf(ModelEvent.ToolCallStarted)
    }

    private fun delta(event: JsonObject): List<ModelEvent> {
        val delta = event.child("delta") ?: return emptyList()
        return when (delta.text("type")) {
            "text_delta" -> listOfNotNull(delta.text("text")?.let(ModelEvent::Text))
            "input_json_delta" -> {
                if (!calls.add(event.index(), delta.text("partial_json").orEmpty())) throw AnthropicFailed("the model sent tool input for a block it never started")
                emptyList()
            }
            else -> emptyList()
        }
    }

    private fun ending(event: JsonObject): List<ModelEvent> {
        event.child("delta")?.text("stop_reason")?.let { stopReason = it }
        event.child("usage")?.let { final -> usage = usage?.copy(output = AnthropicUsage.output(final)) }
        return emptyList()
    }

    private fun stop(): List<ModelEvent> {
        stopped = true
        return calls.finish(FINISHES[stopReason] ?: ModelFinish.Other)
    }

    private fun failure(event: JsonObject): AnthropicFailed {
        val type = event.child("error")?.text("type")?.takeIf(PLAIN_WORD::matches) ?: "error"
        return AnthropicFailed("the model's server sent $type", why = type)
    }

    private companion object {
        val PLAIN_WORD = Regex("[a-z_]+")

        val FINISHES = mapOf(
            "end_turn" to ModelFinish.Stop,
            "tool_use" to ModelFinish.Stop,
            "stop_sequence" to ModelFinish.Stop,
            "max_tokens" to ModelFinish.MaxTokens,
            "refusal" to ModelFinish.Blocked,
        )

        fun JsonObject.index(): Int = (get("index") as? JsonPrimitive)?.intOrNull ?: throw AnthropicFailed("the model sent a block with no index")

        fun JsonObject.child(name: String): JsonObject? = get(name) as? JsonObject

        fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() }
    }
}
