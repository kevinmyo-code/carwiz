package app.otto.anthropic

import app.otto.voice.ModelUsage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

internal object AnthropicUsage {
    fun atStart(usage: JsonObject): ModelUsage {
        val cached = usage.count("cache_read_input_tokens")
        val cacheWrite = usage.count("cache_creation_input_tokens")
        return ModelUsage(prompt = usage.count("input_tokens") + cached + cacheWrite, cached = cached, cacheWrite = cacheWrite, output = output(usage))
    }

    fun output(usage: JsonObject): Int = usage.count("output_tokens")

    private fun JsonObject.count(name: String): Int = (get(name) as? JsonPrimitive)?.intOrNull ?: 0
}
