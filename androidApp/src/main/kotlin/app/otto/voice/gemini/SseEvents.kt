package app.otto.voice.gemini

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

object SseEvents {
    private const val DATA = "data:"
    private const val DONE = "[DONE]"

    fun event(line: String): JsonObject? {
        if (!line.startsWith(DATA)) return null
        val payload = line.removePrefix(DATA).trim()
        if (payload.isEmpty() || payload == DONE) return null
        return Json.parseToJsonElement(payload).jsonObject
    }
}
