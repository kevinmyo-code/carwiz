package app.otto.gemini

import app.otto.voice.AudioWindow
import app.otto.voice.QueryEscape
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object LiveTranscribeWire {
    const val MODEL = "gemini-transcribe-live-1"
    const val SEND_BYTES = 3_200
    const val HOST = "wss://generativelanguage.googleapis.com/"
    const val PATH = "ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
    const val CONSTRAINED_PATH = "${PATH}Constrained"
    const val NO_ANSWER = -1
    val WARM_FOR = 45.seconds
    val PING_EVERY = 10.seconds
    private const val ABNORMAL_CLOSE = 1006
    private val HTTP_STATUS = 400..599

    fun url(key: String, address: String): String = "$address?key=${QueryEscape.of(key)}"

    fun constrainedUrl(token: String): String = "$HOST$CONSTRAINED_PATH?access_token=${QueryEscape.of(token)}"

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
        put("mimeType", "audio/pcm;rate=${AudioWindow.SAMPLE_RATE_HZ}")
        put("data", Base64.encode(pcm))
    }

    fun parse(text: String): LiveMessage {
        val element = try {
            Json.parseToJsonElement(text)
        } catch (e: SerializationException) {
            return LiveMessage.Unreadable("not_json")
        }
        val message = element as? JsonObject ?: return LiveMessage.Unreadable("not_object")
        message.errorCategory()?.let { return LiveMessage.Refused(it) }
        val content = message.obj("serverContent")
        if (message.blockReason() != null || content?.blockReason() != null) return LiveMessage.Refused("blocked")
        if ("setupComplete" in message) return LiveMessage.SetupComplete
        return LiveMessage.Words(
            interim = content?.obj("interimInputTranscription")?.text("text"),
            final = content?.obj("inputTranscription")?.text("text"),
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
}
