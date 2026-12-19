package app.otto.cartesia

import app.otto.voice.ExpectedWords
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

sealed interface InkMessage {
    data class Transcript(val text: String, val final: Boolean) : InkMessage

    data object FlushDone : InkMessage

    data object Done : InkMessage

    data class Refused(val status: Int?, val reason: String) : InkMessage

    data class Unreadable(val kind: String) : InkMessage
}

object InkWire {
    const val MODEL = "ink-2"
    const val FINALIZE = "finalize"
    private const val KEYTERMS_MAX = 100
    private const val KEYTERM_CHARS_MAX = 1_200

    fun keyterms(expected: ExpectedWords): List<String> {
        var chars = 0
        return expected.words.take(KEYTERMS_MAX).takeWhile { term ->
            chars += term.length
            chars <= KEYTERM_CHARS_MAX
        }
    }

    fun parse(text: String): InkMessage {
        val message = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (notJson: SerializationException) {
            null
        } ?: return InkMessage.Unreadable("not_json")
        return when (val type = message.field("type")) {
            "transcript" -> InkMessage.Transcript(message.field("text").orEmpty(), (message["is_final"] as? JsonPrimitive)?.booleanOrNull == true)
            "flush_done" -> InkMessage.FlushDone
            "done" -> InkMessage.Done
            "error" -> InkMessage.Refused((message["status_code"] as? JsonPrimitive)?.intOrNull, message.field("message") ?: message.field("title") ?: "no_reason")
            else -> InkMessage.Unreadable(type ?: "no_type")
        }
    }

    private fun JsonObject.field(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull
}
