package app.otto.cartesia

import app.otto.voice.ReplyAudio
import app.otto.voice.Tone
import kotlin.io.encoding.Base64
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

sealed interface SonicMessage {
    val context: String?

    class Audio(override val context: String?, val bytes: ByteArray) : SonicMessage

    data class Done(override val context: String?) : SonicMessage

    data class Refused(override val context: String?, val status: Int?, val reason: String) : SonicMessage

    data class Ignored(override val context: String?) : SonicMessage

    data class Unreadable(val kind: String) : SonicMessage {
        override val context: String? = null
    }
}

object SonicWire {
    const val MODEL = "sonic-3.6"
    private val IGNORED = setOf("timestamps", "phoneme_timestamps", "flush_done")

    const val FIRST_PIECE_BUFFER_MS = 0
    const val WRITING_BUFFER_MS = 200

    fun generation(context: String, sentence: String, tone: Tone): String = request(context, opened(sentence, tone), tone, more = false, bufferMs = null)

    fun written(context: String, piece: String, tone: Tone, more: Boolean, first: Boolean): String =
        request(context, if (first) opened(piece, tone) else piece, tone, more, if (first) FIRST_PIECE_BUFFER_MS else WRITING_BUFFER_MS)

    private fun opened(words: String, tone: Tone): String = if (words.isEmpty()) words else SonicVoice.of(tone).opensWith + words

    private fun request(context: String, sentence: String, tone: Tone, more: Boolean, bufferMs: Int?): String = buildJsonObject {
        val voice = SonicVoice.of(tone)
        put("model_id", MODEL)
        put("transcript", sentence)
        putJsonObject("voice") { put("id", SonicVoice.VOICE) }
        putJsonObject("output_format") {
            put("container", "raw")
            put("encoding", "pcm_s16le")
            put("sample_rate", ReplyAudio.SAMPLE_RATE_HZ)
        }
        put("language", "en")
        put("context_id", context)
        put("continue", more)
        bufferMs?.let { put("max_buffer_delay_ms", it) }
        putJsonObject("generation_config") {
            voice.emotion?.let { put("emotion", it) }
            put("speed", voice.speed)
        }
    }.toString()

    fun cancel(context: String): String = buildJsonObject {
        put("context_id", context)
        put("cancel", true)
    }.toString()

    fun parse(text: String): SonicMessage {
        val message = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (notJson: SerializationException) {
            null
        } ?: return SonicMessage.Unreadable("not_json")
        val context = message.field("context_id")
        return when (val type = message.field("type")) {
            "chunk" -> SonicMessage.Audio(context, Base64.decode(message.field("data").orEmpty()))
            "done" -> SonicMessage.Done(context)
            "error" -> SonicMessage.Refused(context, (message["status_code"] as? JsonPrimitive)?.intOrNull, message.field("message") ?: message.field("title") ?: "no_reason")
            in IGNORED -> SonicMessage.Ignored(context)
            else -> SonicMessage.Unreadable(type ?: "no_type")
        }
    }

    private fun JsonObject.field(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull
}
