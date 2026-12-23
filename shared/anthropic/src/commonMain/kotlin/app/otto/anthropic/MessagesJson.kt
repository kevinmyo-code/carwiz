package app.otto.anthropic

import app.otto.voice.ChatBlock
import app.otto.voice.ChatMessage
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

internal object MessagesJson {
    private val CACHE_CONTROL = "cache_control" to buildJsonObject { put("type", "ephemeral") }

    fun cached(block: JsonObject): JsonObject = JsonObject(block + CACHE_CONTROL)

    fun words(text: String): JsonObject = buildJsonObject {
        put("type", "text")
        put("text", text)
    }

    fun message(message: ChatMessage): JsonObject = buildJsonObject {
        put("role", message.role.wire)
        put("content", JsonArray(blocks(message.blocks)))
    }

    private fun blocks(blocks: List<ChatBlock>): List<JsonObject> {
        val written = mutableListOf<JsonObject>()
        for (block in blocks) {
            when (block) {
                is ChatBlock.Words -> written += words(block.text)
                is ChatBlock.Picture -> written += image(block)
                is ChatBlock.ToolUse -> written += toolUse(block)
                is ChatBlock.ToolResult -> written += toolResult(block)
                ChatBlock.CachePoint -> written[written.lastIndex] = cached(written.last())
            }
        }
        return written
    }

    private fun image(picture: ChatBlock.Picture) = buildJsonObject {
        put("type", "image")
        putJsonObject("source") {
            put("type", "base64")
            put("media_type", picture.photo.type.mime)
            put("data", Base64.encode(picture.photo.bytes))
        }
    }

    private fun toolUse(use: ChatBlock.ToolUse) = buildJsonObject {
        put("type", "tool_use")
        put("id", use.id)
        put("name", use.call.name)
        putJsonObject("input") { use.call.arguments.forEach { (name, value) -> put(name, value) } }
    }

    private fun toolResult(answer: ChatBlock.ToolResult) = buildJsonObject {
        put("type", "tool_result")
        put("tool_use_id", answer.id)
        put("content", told(answer).toString())
    }

    private fun told(answer: ChatBlock.ToolResult) = buildJsonObject {
        put("result", answer.result)
        answer.note?.let { put("note", it) }
    }
}
