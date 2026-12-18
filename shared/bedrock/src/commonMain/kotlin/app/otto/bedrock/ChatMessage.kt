package app.otto.bedrock

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal sealed interface ChatMessage {
    fun json(): JsonObject

    class FromUser(val parts: MutableList<JsonObject>) : ChatMessage {
        override fun json(): JsonObject {
            val texts = parts.mapNotNull { (it["text"] as? JsonPrimitive)?.content }
            val content = if (texts.size == parts.size) JsonPrimitive(texts.joinToString(PART_BREAK)) else JsonArray(parts)
            return json("user", content)
        }
    }

    class FromOtto(val words: StringBuilder, val calls: MutableList<JsonObject>) : ChatMessage {
        override fun json(): JsonObject = buildJsonObject {
            put("role", "assistant")
            if (words.isNotEmpty()) put("content", words.toString())
            if (calls.isNotEmpty()) put("tool_calls", JsonArray(calls))
        }
    }

    class ToolResult(val id: String, val content: String) : ChatMessage {
        override fun json(): JsonObject = buildJsonObject {
            put("role", "tool")
            put("tool_call_id", id)
            put("content", content)
        }
    }

    companion object {
        const val PART_BREAK = "\n\n"

        fun json(role: String, content: JsonElement): JsonObject = buildJsonObject {
            put("role", role)
            put("content", content)
        }
    }
}
