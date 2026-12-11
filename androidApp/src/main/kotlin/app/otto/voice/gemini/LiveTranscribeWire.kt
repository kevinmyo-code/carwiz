package app.otto.voice.gemini

import java.net.URLEncoder
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object LiveTranscribeWire {
    const val MODEL = "gemini-3.5-transcribe-live"
    const val SEND_BYTES = 3_200
    private const val ADDRESS = "wss://generativelanguage.googleapis.com/ws/" +
        "google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
    private const val NO_ANSWER = -1
    private const val ABNORMAL_CLOSE = 1006
    private val HTTP_STATUS = 400..599

    fun url(key: String): String = "$ADDRESS?key=${URLEncoder.encode(key, Charsets.UTF_8.name())}"

    fun setup(): String = buildJsonObject {
        putJsonObject("setup") {
            put("model", "models/$MODEL")
            putJsonObject("generationConfig") { putJsonArray("responseModalities") { add("TEXT") } }
            putJsonObject("realtimeInputConfig") { putJsonObject("automaticActivityDetection") { put("disabled", true) } }
            putJsonObject("inputAudioTranscription") { putJsonArray("languageCodes") { add("en-US") } }
        }
    }.toString()

    fun activityStart(): String = realtime("activityStart") {}

    fun activityEnd(): String = realtime("activityEnd") {}

    fun audio(pcm: ByteArray): String = realtime("audio") {
        put("mimeType", "audio/pcm;rate=16000")
        put("data", Base64.getEncoder().encodeToString(pcm))
    }

    fun parse(text: String): LiveMessage? {
        val message = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
        message.obj("error")?.let { return LiveMessage.Refused(GeminiFailed.category(it["code"]?.jsonPrimitive?.content.orEmpty())) }
        val content = message.obj("serverContent")
        if (blocked(message) || content?.let(::blocked) == true) return LiveMessage.Refused("blocked")
        if ("setupComplete" in message) return LiveMessage.SetupComplete
        return LiveMessage.Words(
            interim = content?.words("interimInputTranscription"),
            final = content?.words("inputTranscription"),
            complete = content?.flag("turnComplete") == true || content?.flag("generationComplete") == true,
        )
    }

    fun closeReason(code: Int): String = when (code) {
        NO_ANSWER, ABNORMAL_CLOSE -> "no_answer"
        in HTTP_STATUS -> GeminiFailed.category(code.toString())
        else -> "socket_closed_$code"
    }

    private fun realtime(name: String, body: JsonObjectBuilder.() -> Unit): String =
        buildJsonObject { putJsonObject("realtimeInput") { putJsonObject(name, body) } }.toString()

    private fun blocked(holder: JsonObject): Boolean =
        holder.obj("promptFeedback")?.get("blockReason")?.jsonPrimitive?.content.orEmpty().isNotEmpty()

    private fun JsonObject.obj(name: String): JsonObject? = get(name) as? JsonObject

    private fun JsonObject.words(field: String): String? = obj(field)?.get("text")?.jsonPrimitive?.content?.takeIf { it.isNotEmpty() }

    private fun JsonObject.flag(name: String): Boolean = get(name)?.jsonPrimitive?.booleanOrNull == true
}
