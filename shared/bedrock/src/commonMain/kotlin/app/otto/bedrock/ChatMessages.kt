package app.otto.bedrock

import app.otto.voice.ModelMessage
import app.otto.voice.PromptTurn
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

internal object ChatMessages {
    fun of(turns: List<PromptTurn>): List<ChatMessage> {
        val messages = mutableListOf<ChatMessage>()
        var calls = 0
        var answers = 0
        for (turn in turns) {
            when (turn) {
                is PromptTurn.Note -> messages.user(text(turn.text))
                is PromptTurn.Said -> when (val said = turn.message) {
                    is ModelMessage.UserSaid -> messages.user(text(said.text))
                    is ModelMessage.UserShowed -> messages.user(image(said))
                    is ModelMessage.AppNoticed -> messages.user(text(said.text))
                    is ModelMessage.AppRan -> messages.user(text(said.text))
                    is ModelMessage.OttoSaid -> messages.otto().words.append(said.text)
                    is ModelMessage.ToolCalled -> messages.otto().calls += call(callId(calls++), said)
                    is ModelMessage.ToolAnswered -> messages += ChatMessage.ToolResult(callId(answers++), result(said))
                }
            }
        }
        return messages
    }

    fun callId(n: Int) = "call_$n"

    private fun MutableList<ChatMessage>.user(part: JsonObject) {
        (lastOrNull() as? ChatMessage.FromUser)?.parts?.add(part) ?: add(ChatMessage.FromUser(mutableListOf(part)))
    }

    private fun MutableList<ChatMessage>.otto(): ChatMessage.FromOtto =
        lastOrNull() as? ChatMessage.FromOtto ?: ChatMessage.FromOtto(StringBuilder(), mutableListOf()).also(::add)

    private fun text(words: String) = buildJsonObject {
        put("type", "text")
        put("text", words)
    }

    private fun image(showed: ModelMessage.UserShowed) = buildJsonObject {
        put("type", "image_url")
        putJsonObject("image_url") { put("url", "data:${showed.photo.type.mime};base64,${Base64.encode(showed.photo.bytes)}") }
    }

    private fun call(id: String, called: ModelMessage.ToolCalled) = buildJsonObject {
        put("id", id)
        put("type", "function")
        putJsonObject("function") {
            put("name", called.call.name)
            put("arguments", buildJsonObject { called.call.arguments.forEach { (name, value) -> put(name, value) } }.toString())
        }
    }

    private fun result(answered: ModelMessage.ToolAnswered): String = buildJsonObject {
        put("result", answered.result)
        answered.note?.let { put("note", it) }
    }.toString()
}
