package app.otto.anthropic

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

object MessagesRequest {
    const val MODEL = "claude-haiku-5-5"

    fun body(request: ModelRequest): JsonObject = body(PromptStart.of(request), ModelPrompt.turns(request), ModelPrompt.MAX_OUTPUT_TOKENS, request.mustCall)

    fun primer(start: PromptStart): JsonObject = body(start, ModelPrompt.PRIMER, ModelPrompt.PRIMER_OUTPUT_TOKENS)

    private fun body(start: PromptStart, turns: List<PromptTurn>, maxTokens: Int, mustCall: OttoTool? = null): JsonObject = buildJsonObject {
        put("model", MODEL)
        put("max_tokens", maxTokens)
        putJsonArray("system") {
            add(MessagesJson.words(start.brief.text))
            add(MessagesJson.cached(MessagesJson.words(HaikuLines.TEXT)))
        }
        if (start.tools.isNotEmpty()) put("tools", tools(start))
        mustCall?.let { tool ->
            putJsonObject("tool_choice") {
                put("type", "tool")
                put("name", tool.toolName)
            }
        }
        put("messages", JsonArray(ChatMessages.of(turns, toolBlocks = start.tools.isNotEmpty()).map(MessagesJson::message)))
        put("stream", true)
        putJsonObject("thinking") { put("type", "disabled") }
        putJsonObject("output_config") { put("effort", "low") }
    }

    private fun tools(start: PromptStart): JsonArray {
        val declared = start.tools.map { tool(it, start.units) }
        return JsonArray(declared.dropLast(1) + MessagesJson.cached(declared.last()))
    }

    private fun tool(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        put("name", tool.toolName)
        put("description", tool.description)
        put("input_schema", ToolSchema.parameters(tool, units))
    }
}
