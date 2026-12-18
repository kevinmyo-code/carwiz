package app.otto.gemini

import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GeminiSpeechWire {
    const val MODEL = "gemini-3.8-flash-lite-tts"
    const val VERTEX_LOCATION = "us"
    const val VOICE = "Charon"
    private const val DEFAULT_RATE_HZ = 24_000
    private val RATE = Regex("rate=(\\d+)")

    class Audio(val rateHz: Int, val bytes: ByteArray)

    fun body(sentence: String, style: String?): JsonObject = buildJsonObject {
        putJsonArray("contents") {
            addJsonObject {
                put("role", "user")
                putJsonArray("parts") {
                    addJsonObject {
                        put("text", sentence)
                        style?.let { putJsonObject("speechMetadata") { put("style", it) } }
                    }
                }
            }
        }
        putJsonObject("generationConfig") {
            putJsonArray("responseModalities") { add("AUDIO") }
            putJsonObject("speechConfig") { putJsonObject("voiceConfig") { put("voice", VOICE) } }
        }
    }

    fun audioOf(event: JsonObject): List<Audio> {
        event.errorCategory()?.let { throw GeminiFailed("text to speech refused: $it") }
        event.blockReason()?.let { throw GeminiFailed("text to speech blocked: $it") }
        val parts = candidate(event)?.obj("content")?.list("parts").orEmpty()
        return parts.mapNotNull { it.obj("inlineData") }.mapNotNull(::audio)
    }

    fun finishReasonOf(event: JsonObject): String? = candidate(event)?.text("finishReason")

    private fun candidate(event: JsonObject): JsonObject? = event.list("candidates").firstOrNull()

    private fun audio(inline: JsonObject): Audio? {
        val data = inline.text("data") ?: return null
        val rate = inline.text("mimeType")?.let { RATE.find(it) }?.groupValues?.get(1)?.toInt() ?: DEFAULT_RATE_HZ
        return Audio(rate, Base64.decode(data))
    }
}
