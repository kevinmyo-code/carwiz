package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.ModelMessage
import app.otto.voice.ModelPrompt
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.PromptStart
import app.otto.voice.PromptTurn
import app.otto.voice.ToolSchema
import app.otto.voice.ToolUse
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object ConverseRequest {
    const val MODEL = "us.anthropic.claude-haiku-4-5-20251001-v1:0"

    private val PRIMER = listOf(PromptTurn.Said(ModelMessage.UserSaid("Hi")))

    fun body(request: ModelRequest): JsonObject {
        val declared = if (request.toolUse == ToolUse.Undeclared) emptyList() else request.tools
        return body(PromptStart(request.brief, declared, request.units), ModelPrompt.turns(request), ModelPrompt.MAX_OUTPUT_TOKENS)
    }

    fun primer(start: PromptStart): JsonObject = body(start, PRIMER, maxTokens = 1)

    private fun body(start: PromptStart, turns: List<PromptTurn>, maxTokens: Int): JsonObject = buildJsonObject {
        putJsonArray("system") {
            add(buildJsonObject { put("text", start.brief.text) })
            add(ConverseMessages.CACHE_POINT)
        }
        put("messages", JsonArray(ConverseMessages.of(turns, toolBlocks = start.tools.isNotEmpty()).map { it.json() }))
        if (start.tools.isNotEmpty()) {
            putJsonObject("toolConfig") {
                put("tools", JsonArray(start.tools.map { tool(it, start.units) } + ConverseMessages.CACHE_POINT))
            }
        }
        putJsonObject("inferenceConfig") { put("maxTokens", maxTokens) }
    }

    private fun tool(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        putJsonObject("toolSpec") {
            put("name", tool.toolName)
            put("description", tool.description)
            putJsonObject("inputSchema") { put("json", ToolSchema.parameters(tool, units) ?: NO_PARAMETERS) }
        }
    }

    private val NO_PARAMETERS = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {}
    }
}
