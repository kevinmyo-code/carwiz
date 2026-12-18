package app.otto.bedrock

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class ConverseMessage(val role: Role, val content: MutableList<JsonObject>) {
    enum class Role(val wire: String, val joiner: String) {
        User("user", "\n\n"),
        Assistant("assistant", ""),
    }

    fun json(): JsonObject = buildJsonObject {
        put("role", role.wire)
        put("content", JsonArray(content.sortedBy { if (it.containsKey(TOOL_RESULT)) 0 else 1 }))
    }

    companion object {
        const val TOOL_RESULT = "toolResult"
    }
}
