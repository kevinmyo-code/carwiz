package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.LiveEvent
import app.otto.voice.LiveSetup
import app.otto.voice.OttoTool
import app.otto.voice.Pcm16Joiner
import app.otto.voice.Photo
import app.otto.voice.ReplyAudio
import app.otto.voice.ToolReply
import app.otto.voice.ToolSchema
import kotlin.io.encoding.Base64
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object LiveVoiceWire {
    const val MODEL = "gemini-live-1"
    const val VOICE = "Charon"
    const val COMPRESS_FROM_TOKENS = 16_000
    const val COMPRESS_TO_TOKENS = 8_000
    private const val BLOCKING = "BLOCKING"
    private const val USER = "user"

    fun setup(setup: LiveSetup, resumeFrom: String?): String = buildJsonObject {
        putJsonObject("setup") {
            put("model", "models/$MODEL")
            putJsonObject("generationConfig") {
                putJsonArray("responseModalities") { add("AUDIO") }
                putJsonObject("speechConfig") { putJsonObject("voiceConfig") { putJsonObject("prebuiltVoiceConfig") { put("voiceName", VOICE) } } }
            }
            putJsonObject("systemInstruction") {
                putJsonArray("parts") {
                    addJsonObject { put("text", setup.brief) }
                    addJsonObject { put("text", setup.facts) }
                }
            }
            putJsonArray("tools") { addJsonObject { putJsonArray("functionDeclarations") { setup.tools.forEach { add(declaration(it, setup.units)) } } } }
            putJsonObject("realtimeInputConfig") { putJsonObject("automaticActivityDetection") { put("disabled", true) } }
            putJsonObject("inputAudioTranscription") {}
            putJsonObject("outputAudioTranscription") {}
            putJsonObject("contextWindowCompression") {
                put("triggerTokens", COMPRESS_FROM_TOKENS.toString())
                putJsonObject("slidingWindow") { put("targetTokens", COMPRESS_TO_TOKENS.toString()) }
            }
            putJsonObject("sessionResumption") { resumeFrom?.let { put("handle", it) } }
        }
    }.toString()

    fun note(text: String): String = userTurn(text, photo = null, turnComplete = false)

    fun ask(text: String, photo: Photo?): String = userTurn(text, photo, turnComplete = true)

    fun answer(call: LiveEvent.ToolCall, reply: ToolReply): String = buildJsonObject {
        putJsonObject("toolResponse") {
            putJsonArray("functionResponses") {
                addJsonObject {
                    put("id", call.id)
                    put("name", call.name)
                    putJsonObject("response") {
                        put("result", reply.result)
                        reply.say?.let { put("say", it) }
                        reply.facts?.let { put("facts", it) }
                    }
                }
            }
        }
    }.toString()

    fun parse(text: String, audio: Pcm16Joiner): List<LiveVoiceMessage> {
        val message = try {
            Json.parseToJsonElement(text) as? JsonObject ?: return listOf(LiveVoiceMessage.Unreadable("not_object"))
        } catch (e: SerializationException) {
            return listOf(LiveVoiceMessage.Unreadable("not_json"))
        }
        message.errorCategory()?.let { return listOf(LiveVoiceMessage.Refused(it)) }
        if (message.blockReason() != null || message.obj("serverContent")?.blockReason() != null) return listOf(LiveVoiceMessage.Refused("blocked"))
        return buildList {
            if ("setupComplete" in message) add(LiveVoiceMessage.SetupComplete)
            if ("goAway" in message) add(LiveVoiceMessage.GoAway)
            message.obj("sessionResumptionUpdate")?.takeIf { it.flag("resumable") }?.text("newHandle")?.let { add(LiveVoiceMessage.Resumable(it)) }
            val events = content(message, audio) + calls(message) + listOfNotNull(usage(message))
            if (events.isNotEmpty()) add(LiveVoiceMessage.Heard(events))
        }
    }

    private fun declaration(tool: OttoTool, units: Units): JsonObject = buildJsonObject {
        put("name", tool.toolName)
        put("description", tool.description)
        ToolSchema.parameters(tool, units)?.let { put("parameters", it) }
        put("behavior", BLOCKING)
    }

    private fun userTurn(text: String, photo: Photo?, turnComplete: Boolean): String = buildJsonObject {
        putJsonObject("clientContent") {
            putJsonArray("turns") {
                addJsonObject {
                    put("role", USER)
                    putJsonArray("parts") {
                        photo?.let { addJsonObject { inline(it) } }
                        addJsonObject { put("text", text) }
                    }
                }
            }
            put("turnComplete", turnComplete)
        }
    }.toString()

    private fun JsonObjectBuilder.inline(photo: Photo) = putJsonObject("inlineData") {
        put("mimeType", photo.type.mime)
        put("data", Base64.encode(photo.bytes))
    }

    private fun content(message: JsonObject, audio: Pcm16Joiner): List<LiveEvent> {
        val content = message.obj("serverContent") ?: return emptyList()
        return buildList {
            content.obj("inputTranscription")?.text("text")?.let { add(LiveEvent.UserWords(it)) }
            content.obj("modelTurn")?.list("parts").orEmpty().mapNotNull { it.obj("inlineData")?.text("data") }.forEach { data ->
                add(LiveEvent.Audio(ReplyAudio(audio.join(Base64.decode(data)))))
            }
            content.obj("outputTranscription")?.text("text")?.let { add(LiveEvent.OttoWords(it)) }
            if (content.flag("interrupted")) add(LiveEvent.Interrupted)
            if (content.flag("turnComplete")) add(LiveEvent.TurnDone)
        }
    }

    private fun calls(message: JsonObject): List<LiveEvent> = message.obj("toolCall")?.list("functionCalls").orEmpty().map { call ->
        LiveEvent.ToolCall(
            checkNotNull(call.text("id")) { "Gemini Live called a tool with no id" },
            checkNotNull(call.text("name")) { "Gemini Live called a tool with no name" },
            GeminiTextEvents.toolArguments(call),
        )
    }

    private fun usage(message: JsonObject): LiveEvent.Usage? {
        val usage = message.obj("usageMetadata") ?: return null
        fun count(name: String): Int = usage[name]?.jsonPrimitive?.int ?: 0
        return LiveEvent.Usage(count("promptTokenCount"), count("cachedContentTokenCount"), count("responseTokenCount"))
    }
}
