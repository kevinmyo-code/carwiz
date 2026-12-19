package app.otto.bedrock

import app.otto.bedrock.ConverseMessage.Role
import app.otto.bedrock.ConverseMessage.Role.Assistant
import app.otto.bedrock.ConverseMessage.Role.User
import app.otto.voice.ModelMessage
import app.otto.voice.PromptTurn
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

internal object ConverseMessages {
    private const val TEXT = "text"

    fun of(turns: List<PromptTurn>, toolBlocks: Boolean): List<ConverseMessage> {
        val messages = mutableListOf<ConverseMessage>()
        var calls = 0
        var answers = 0
        var askedAt = -1
        for (turn in turns) {
            when (turn) {
                is PromptTurn.Note -> messages.say(User, turn.text)
                is PromptTurn.Said -> when (val said = turn.message) {
                    is ModelMessage.UserSaid -> messages.say(User, said.text)
                    is ModelMessage.UserShowed -> messages.add(User, image(said))
                    is ModelMessage.AppNoticed -> messages.say(User, said.text)
                    is ModelMessage.AppRan -> messages.say(User, said.text)
                    is ModelMessage.OttoSaid -> messages.say(Assistant, said.text)
                    is ModelMessage.ToolCalled -> messages.add(Assistant, if (toolBlocks) toolUse(toolUseId(calls++), said) else text(called(said)))
                    is ModelMessage.ToolAnswered -> messages.add(User, if (toolBlocks) toolResult(toolUseId(answers++), said) else text(answered(said)))
                }.also { if (turn.message is ModelMessage.FromUser) askedAt = messages.lastIndex }
            }
        }
        messages.getOrNull(askedAt - 1)?.content?.add(CACHE_POINT)
        return messages
    }

    val CACHE_POINT = buildJsonObject { putJsonObject("cachePoint") { put("type", "default") } }

    fun toolUseId(n: Int) = "call_$n"

    private fun MutableList<ConverseMessage>.add(role: Role, block: JsonObject) {
        val last = lastOrNull()
        if (last?.role == role) last.content += block else add(ConverseMessage(role, mutableListOf(block)))
    }

    private fun MutableList<ConverseMessage>.say(role: Role, words: String) {
        val content = lastOrNull()?.takeIf { it.role == role }?.content
        val earlier = (content?.lastOrNull()?.get(TEXT) as? JsonPrimitive)?.content
        when {
            content != null && earlier != null -> content[content.lastIndex] = text(earlier + role.joiner + words)
            words.isNotBlank() -> add(role, text(words))
        }
    }

    private fun text(words: String) = buildJsonObject { put(TEXT, words) }

    private fun called(called: ModelMessage.ToolCalled): String {
        val arguments = called.call.arguments.entries.joinToString(", ") { (name, value) -> "$name=$value" }
        return if (arguments.isEmpty()) "(called ${called.call.name})" else "(called ${called.call.name} with $arguments)"
    }

    private fun answered(answered: ModelMessage.ToolAnswered): String =
        listOfNotNull("(${answered.tool} returned) ${answered.result}", answered.note).joinToString("\n")

    private fun image(showed: ModelMessage.UserShowed) = buildJsonObject {
        putJsonObject("image") {
            put("format", showed.photo.type.mime.substringAfter('/'))
            putJsonObject("source") { put("bytes", Base64.encode(showed.photo.bytes)) }
        }
    }

    private fun toolUse(id: String, called: ModelMessage.ToolCalled) = buildJsonObject {
        putJsonObject("toolUse") {
            put("toolUseId", id)
            put("name", called.call.name)
            putJsonObject("input") { called.call.arguments.forEach { (name, value) -> put(name, value) } }
        }
    }

    private fun toolResult(id: String, answered: ModelMessage.ToolAnswered) = buildJsonObject {
        putJsonObject(ConverseMessage.TOOL_RESULT) {
            put("toolUseId", id)
            putJsonArray("content") {
                add(
                    buildJsonObject {
                        putJsonObject("json") {
                            put("result", answered.result)
                            answered.note?.let { put("note", it) }
                        }
                    },
                )
            }
        }
    }
}
