package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.ModelMessage
import app.otto.voice.ModelPrompt
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.PromptTurn
import app.otto.voice.ToolSchema
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GeminiTextRequest {
    const val MODEL = "gemini-3.5-flash-lite"
    private const val THINKING_LEVEL = "minimal"
    private const val USER = "user"
    private const val OTTO = "model"

    fun body(request: ModelRequest, signatures: Map<Int, String>): JsonObject = buildJsonObject {
        putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", request.brief.text) } } }
        putJsonArray("tools") { addJsonObject { putJsonArray("functionDeclarations") { OttoTool.entries.forEach { add(declaration(it, request.units)) } } } }
        if (!request.toolsAllowed) putJsonObject("toolConfig") { putJsonObject("functionCallingConfig") { put("mode", "NONE") } }
        put("contents", JsonArray(merged(turns(request, signatures))))
        putJsonObject("generationConfig") {
            put("maxOutputTokens", ModelPrompt.MAX_OUTPUT_TOKENS)
            putJsonObject("thinkingConfig") { put("thinkingLevel", THINKING_LEVEL) }
        }
    }

    private fun declaration(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        put("name", tool.toolName)
        put("description", tool.description)
        ToolSchema.parameters(tool, units)?.let { put("parameters", it) }
    }

    private fun turns(request: ModelRequest, signatures: Map<Int, String>): List<Pair<String, JsonObject>> {
        var calls = 0
        return ModelPrompt.turns(request).map { turn ->
            when (turn) {
                is PromptTurn.Note -> USER to text(turn.text)
                is PromptTurn.Said -> turn(turn.message, if (turn.message is ModelMessage.ToolCalled) signatures[calls++] else null)
            }
        }
    }

    private fun turn(message: ModelMessage, signature: String?): Pair<String, JsonObject> = when (message) {
        is ModelMessage.UserSaid -> USER to text(message.text)
        is ModelMessage.UserShowed -> USER to buildJsonObject {
            putJsonObject("inlineData") {
                put("mimeType", message.photo.type.mime)
                put("data", Base64.encode(message.photo.bytes))
            }
        }
        is ModelMessage.AppNoticed -> USER to text(message.text)
        is ModelMessage.AppRan -> USER to text(message.text)
        is ModelMessage.OttoSaid -> OTTO to text(message.text)
        is ModelMessage.ToolCalled -> OTTO to buildJsonObject {
            putJsonObject("functionCall") {
                put("name", message.call.name)
                putJsonObject("args") { message.call.arguments.forEach { (name, value) -> put(name, value) } }
            }
            signature?.let { put("thoughtSignature", it) }
        }
        is ModelMessage.ToolAnswered -> USER to buildJsonObject {
            putJsonObject("functionResponse") {
                put("name", message.tool)
                putJsonObject("response") {
                    put("result", message.result)
                    message.note?.let { put("note", it) }
                }
            }
        }
    }

    private fun merged(turns: List<Pair<String, JsonObject>>): List<JsonObject> {
        val runs = mutableListOf<Pair<String, MutableList<JsonObject>>>()
        for ((role, part) in turns) {
            val last = runs.lastOrNull()
            if (last?.first == role) last.second += part else runs += role to mutableListOf(part)
        }
        return runs.map { (role, parts) ->
            buildJsonObject {
                put("role", role)
                put("parts", JsonArray(parts))
            }
        }
    }

    private fun text(words: String) = buildJsonObject { put("text", words) }
}
