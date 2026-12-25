package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.ChatMessages
import app.otto.voice.ModelPrompt
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.PromptStart
import app.otto.voice.PromptTurn
import app.otto.voice.ToolSchema
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object ConverseRequest {
    const val MODEL = "us.anthropic.claude-haiku-4-5-20251001-v1:0"

    fun body(request: ModelRequest): JsonObject = body(PromptStart.of(request), ModelPrompt.turns(request), ModelPrompt.MAX_OUTPUT_TOKENS, request.mustCall)

    fun primer(start: PromptStart): JsonObject = body(start, ModelPrompt.PRIMER, ModelPrompt.PRIMER_OUTPUT_TOKENS)

    private fun body(start: PromptStart, turns: List<PromptTurn>, maxTokens: Int, mustCall: OttoTool? = null): JsonObject = buildJsonObject {
        putJsonArray("system") {
            add(buildJsonObject { put("text", start.brief.text) })
            add(ConverseMessages.CACHE_POINT)
        }
        put("messages", JsonArray(ChatMessages.of(turns, toolBlocks = start.tools.isNotEmpty()).map(ConverseMessages::json)))
        if (start.tools.isNotEmpty()) {
            putJsonObject("toolConfig") {
                put("tools", JsonArray(start.tools.map { tool(it, start.units) } + ConverseMessages.CACHE_POINT))
                mustCall?.let { tool -> putJsonObject("toolChoice") { putJsonObject("tool") { put("name", tool.toolName) } } }
            }
        }
        putJsonObject("inferenceConfig") { put("maxTokens", maxTokens) }
    }

    private fun tool(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        putJsonObject("toolSpec") {
            put("name", tool.toolName)
            put("description", tool.description)
            putJsonObject("inputSchema") { put("json", ToolSchema.parameters(tool, units)) }
        }
    }
}
