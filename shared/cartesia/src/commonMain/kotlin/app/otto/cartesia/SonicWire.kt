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

    data class Flushed(override val context: String?) : SonicMessage

    data class Done(override val context: String?) : SonicMessage

    data class Refused(override val context: String?, val status: Int?, val reason: String) : SonicMessage

    data class Ignored(override val context: String?) : SonicMessage

    data class Unreadable(val kind: String) : SonicMessage {
        override val context: String? = null
    }
}

object SonicWire {
    const val MODEL = "sonic-3.6"
    private val IGNORED = setOf("timestamps", "phoneme_timestamps")

    const val FIRST_PIECE_BUFFER_MS = 0
    const val WRITING_BUFFER_MS = 200

    fun words(context: String, words: String, tone: Tone, speaker: SonicSpeaker, first: Boolean): String =
        if (first) request(context, SonicVoice.of(tone).opensWith + words, tone, speaker, bufferMs = FIRST_PIECE_BUFFER_MS) else request(context, words, tone, speaker)

    fun flush(context: String, tone: Tone, speaker: SonicSpeaker): String = request(context, "", tone, speaker, flush = true)

    fun end(context: String, tone: Tone, speaker: SonicSpeaker): String = request(context, "", tone, speaker, more = false)

    private fun request(context: String, words: String, tone: Tone, speaker: SonicSpeaker, more: Boolean = true, flush: Boolean = false, bufferMs: Int = WRITING_BUFFER_MS): String = buildJsonObject {
        val voice = SonicVoice.of(tone)
        put("model_id", MODEL)
        put("transcript", words)
        putJsonObject("voice") { put("id", speaker.voiceId) }
        putJsonObject("output_format") {
            put("container", "raw")
            put("encoding", "pcm_s16le")
            put("sample_rate", ReplyAudio.SAMPLE_RATE_HZ)
        }
        put("language", "en")
        put("context_id", context)
        put("continue", more)
        if (flush) put("flush", true)
        put("max_buffer_delay_ms", bufferMs)
        putJsonObject("generation_config") {
            voice.emotion?.let { put("emotion", it) }
            put("speed", speaker.speed(voice))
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
            "flush_done" -> SonicMessage.Flushed(context)
            "done" -> SonicMessage.Done(context)
            "error" -> SonicMessage.Refused(context, (message["status_code"] as? JsonPrimitive)?.intOrNull, message.field("message") ?: message.field("title") ?: "no_reason")
            in IGNORED -> SonicMessage.Ignored(context)
            else -> SonicMessage.Unreadable(type ?: "no_type")
        }
    }

    private fun JsonObject.field(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull
}
