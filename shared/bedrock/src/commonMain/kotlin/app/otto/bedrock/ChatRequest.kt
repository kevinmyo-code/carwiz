package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.ModelPrompt
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.ToolSchema
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object ChatRequest {
    const val MODEL = "google.gemma-4-31b"

    fun body(request: ModelRequest): JsonObject = buildJsonObject {
        put("model", MODEL)
        put("stream", true)
        putJsonObject("stream_options") { put("include_usage", true) }
        put("max_tokens", ModelPrompt.MAX_OUTPUT_TOKENS)
        if (request.tools.isNotEmpty()) {
            putJsonArray("tools") { request.tools.forEach { add(tool(it, request.units)) } }
            put("tool_choice", if (request.toolsAllowed) "auto" else "none")
        }
        put("messages", JsonArray(listOf(ChatMessage.json("system", JsonPrimitive(request.brief.text))) + ChatMessages.of(ModelPrompt.turns(request)).map { it.json() }))
    }

    private fun tool(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        put("type", "function")
        putJsonObject("function") {
            put("name", tool.toolName)
            put("description", tool.description)
            put("parameters", ToolSchema.parameters(tool, units) ?: NO_PARAMETERS)
        }
    }

    private val NO_PARAMETERS = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {}
    }
}
