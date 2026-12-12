package app.otto.voice.gemini

import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import java.util.Base64
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GeminiTextRequest {
    const val MODEL = "gemini-3.5-flash-lite"
    private const val MAX_OUTPUT_TOKENS = 800
    private const val USER = "user"
    private const val OTTO = "model"

    fun body(request: ModelRequest, recall: Recall): JsonObject = buildJsonObject {
        putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", OttoBrief.INSTRUCTIONS) } } }
        val turns = listOf(USER to text(OttoBrief.facts(request.car, recall))) + request.conversation.map(::turn)
        put("contents", JsonArray(merged(turns)))
        putJsonObject("generationConfig") { put("maxOutputTokens", MAX_OUTPUT_TOKENS) }
    }

    private fun turn(message: ModelMessage): Pair<String, JsonObject> = when (message) {
        is ModelMessage.UserSaid -> USER to text(message.text)
        is ModelMessage.UserShowed -> USER to buildJsonObject {
            putJsonObject("inlineData") {
                put("mimeType", message.photo.type.mime)
                put("data", Base64.getEncoder().encodeToString(message.photo.bytes))
            }
        }
        is ModelMessage.OttoSaid -> OTTO to text(message.text)
        is ModelMessage.ToolCalled -> OTTO to buildJsonObject {
            putJsonObject("functionCall") {
                put("name", message.call.name)
                putJsonObject("args") { message.call.arguments.forEach { (name, value) -> put(name, value) } }
            }
        }
        is ModelMessage.ToolAnswered -> USER to buildJsonObject {
            putJsonObject("functionResponse") {
                put("name", message.tool)
                putJsonObject("response") { put("result", message.result) }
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
