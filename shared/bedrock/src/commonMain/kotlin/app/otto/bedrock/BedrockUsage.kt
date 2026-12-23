package app.otto.bedrock

import app.otto.voice.ModelUsage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

internal object BedrockUsage {
    fun of(usage: JsonObject): ModelUsage {
        val cached = usage.count("cacheReadInputTokens")
        val cacheWrite = usage.count("cacheWriteInputTokens")
        return ModelUsage(
            prompt = usage.count("inputTokens") + cached + cacheWrite,
            cached = cached,
            cacheWrite = cacheWrite,
            output = usage.count("outputTokens"),
        )
    }

    private fun JsonObject.count(name: String): Int = (get(name) as? JsonPrimitive)?.intOrNull ?: 0
}
