package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.BriefState
import app.otto.voice.AdapterSeen
import app.otto.voice.OttoBrief
import app.otto.voice.OttoTool
import app.otto.voice.ParameterType
import app.otto.voice.Recall
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GeminiTextRequest {
    const val MODEL = "gemini-3.5-flash-lite"
    private const val MAX_OUTPUT_TOKENS = 800
    private const val THINKING_LEVEL = "minimal"
    private const val USER = "user"
    private const val OTTO = "model"

    fun body(request: ModelRequest, recall: Recall, signatures: Map<Int, String>, units: Units): JsonObject = buildJsonObject {
        putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", OttoBrief.compose(BriefState(request.car, request.adapter, units)).text) } } }
        putJsonArray("tools") { addJsonObject { putJsonArray("functionDeclarations") { OttoTool.entries.forEach { add(declaration(it, units)) } } } }
        if (!request.toolsAllowed) putJsonObject("toolConfig") { putJsonObject("functionCallingConfig") { put("mode", "NONE") } }
        val turns = listOf(USER to text(OttoBrief.facts(request.car, request.adapter, request.knownIssues, recall, units, request.zone))) + conversationTurns(request.conversation, signatures)
        put("contents", JsonArray(merged(withTurnNotes(turns, request))))
        putJsonObject("generationConfig") {
            put("maxOutputTokens", MAX_OUTPUT_TOKENS)
            putJsonObject("thinkingConfig") { put("thinkingLevel", THINKING_LEVEL) }
        }
    }

    private fun declaration(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        put("name", tool.toolName)
        put("description", tool.description)
        val parameters = tool.parameters(units)
        if (parameters.isEmpty()) return@buildJsonObject
        putJsonObject("parameters") {
            put("type", "object")
            putJsonObject("properties") {
                parameters.forEach { parameter ->
                    putJsonObject(parameter.name) {
                        schema(parameter.type)
                        put("description", parameter.description)
                    }
                }
            }
            val required = parameters.filter { it.required }
            if (required.isNotEmpty()) putJsonArray("required") { required.forEach { add(it.name) } }
        }
    }

    private fun JsonObjectBuilder.schema(type: ParameterType) {
        when (type) {
            ParameterType.Integer -> put("type", "integer")
            ParameterType.Number -> put("type", "number")
            ParameterType.Text -> put("type", "string")
            ParameterType.YesNo -> put("type", "boolean")
            is ParameterType.OneOf -> {
                put("type", "string")
                putJsonArray("enum") { type.values.forEach { add(it) } }
            }
        }
    }

    private fun conversationTurns(conversation: List<ModelMessage>, signatures: Map<Int, String>): List<Pair<String, JsonObject>> {
        var calls = 0
        return conversation.map { message ->
            val signature = if (message is ModelMessage.ToolCalled) signatures[calls++] else null
            turn(message, signature)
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
                    message.told?.let { put("note", OttoBrief.alreadyTold(it)) }
                }
            }
        }
    }

    private fun withTurnNotes(turns: List<Pair<String, JsonObject>>, request: ModelRequest): List<Pair<String, JsonObject>> {
        val afterLatestUserMessage = request.conversation.indexOfLast { it is ModelMessage.FromUser } + 2
        val added = listOfNotNull(request.live.text, request.cue?.line).map { USER to text(it) }
        return turns.take(afterLatestUserMessage) + added + turns.drop(afterLatestUserMessage)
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
