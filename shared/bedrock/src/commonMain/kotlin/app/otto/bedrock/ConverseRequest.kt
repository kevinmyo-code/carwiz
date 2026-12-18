package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.ModelMessage
import app.otto.voice.ModelPrompt
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.ToolSchema
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object ConverseRequest {
    const val MODEL = "us.anthropic.claude-haiku-4-5-20251001-v1:0"

    fun body(request: ModelRequest): JsonObject = buildJsonObject {
        putJsonArray("system") {
            add(buildJsonObject { put("text", request.brief.text) })
            add(CACHE_POINT)
        }
        put("messages", JsonArray(ConverseMessages.of(ModelPrompt.turns(request)).map { it.json() }))
        if (declaresTools(request)) {
            putJsonObject("toolConfig") {
                put("tools", JsonArray(request.tools.map { tool(it, request.units) } + CACHE_POINT))
            }
        }
        putJsonObject("inferenceConfig") { put("maxTokens", ModelPrompt.MAX_OUTPUT_TOKENS) }
    }

    private fun declaresTools(request: ModelRequest): Boolean =
        request.tools.isNotEmpty() && (request.toolsAllowed || request.conversation.any { it is ModelMessage.ToolCalled })

    private fun tool(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        putJsonObject("toolSpec") {
            put("name", tool.toolName)
            put("description", tool.description)
            putJsonObject("inputSchema") { put("json", ToolSchema.parameters(tool, units) ?: NO_PARAMETERS) }
        }
    }

    private val CACHE_POINT = buildJsonObject { putJsonObject("cachePoint") { put("type", "default") } }

    private val NO_PARAMETERS = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {}
    }
}
