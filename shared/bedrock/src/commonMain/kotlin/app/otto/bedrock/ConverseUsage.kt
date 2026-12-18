package app.otto.bedrock

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

data class ConverseUsage(val prompt: Int, val cached: Int, val cacheWrite: Int, val output: Int) {
    companion object {
        private const val NONE = "none"

        fun of(usage: JsonObject): ConverseUsage {
            val cached = usage.count("cacheReadInputTokens")
            val cacheWrite = usage.count("cacheWriteInputTokens")
            return ConverseUsage(
                prompt = usage.count("inputTokens") + cached + cacheWrite,
                cached = cached,
                cacheWrite = cacheWrite,
                output = usage.count("outputTokens"),
            )
        }

        fun fields(usage: ConverseUsage?): String =
            listOf("prompt_tokens" to usage?.prompt, "cached_tokens" to usage?.cached, "cache_write_tokens" to usage?.cacheWrite, "output_tokens" to usage?.output)
                .joinToString(" ") { (name, count) -> "$name=${count ?: NONE}" }

        private fun JsonObject.count(name: String): Int = (get(name) as? JsonPrimitive)?.intOrNull ?: 0
    }
}
