package app.otto.bedrock

import app.otto.voice.ChatBlock
import app.otto.voice.ChatMessage
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

internal object ConverseMessages {
    val CACHE_POINT = buildJsonObject { putJsonObject("cachePoint") { put("type", "default") } }

    fun json(message: ChatMessage): JsonObject = buildJsonObject {
        put("role", message.role.wire)
        put("content", JsonArray(message.blocks.map(::block)))
    }

    private fun block(block: ChatBlock): JsonObject = when (block) {
        is ChatBlock.Words -> buildJsonObject { put("text", block.text) }
        is ChatBlock.Picture -> image(block)
        is ChatBlock.ToolUse -> toolUse(block)
        is ChatBlock.ToolResult -> toolResult(block)
        ChatBlock.CachePoint -> CACHE_POINT
    }

    private fun image(picture: ChatBlock.Picture) = buildJsonObject {
        putJsonObject("image") {
            put("format", picture.photo.type.mime.substringAfter('/'))
            putJsonObject("source") { put("bytes", Base64.encode(picture.photo.bytes)) }
        }
    }

    private fun toolUse(use: ChatBlock.ToolUse) = buildJsonObject {
        putJsonObject("toolUse") {
            put("toolUseId", use.id)
            put("name", use.call.name)
            putJsonObject("input") { use.call.arguments.forEach { (name, value) -> put(name, value) } }
        }
    }

    private fun toolResult(answer: ChatBlock.ToolResult) = buildJsonObject {
        putJsonObject("toolResult") {
            put("toolUseId", answer.id)
            putJsonArray("content") {
                addJsonObject {
                    putJsonObject("json") {
                        put("result", answer.result)
                        answer.note?.let { put("note", it) }
                    }
                }
            }
        }
    }
}
