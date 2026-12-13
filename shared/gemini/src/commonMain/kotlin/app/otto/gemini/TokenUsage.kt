package app.otto.gemini

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive

data class TokenUsage(val prompt: Int, val cached: Int, val output: Int, val thoughts: Int) {
    private fun counts() = listOf(prompt, cached, output, thoughts)

    companion object {
        private const val NONE = "none"
        private val COUNTS = listOf(
            "prompt_tokens" to "promptTokenCount",
            "cached_tokens" to "cachedContentTokenCount",
            "output_tokens" to "candidatesTokenCount",
            "thought_tokens" to "thoughtsTokenCount",
        )

        fun of(event: JsonObject): TokenUsage? {
            val usage = event.obj("usageMetadata") ?: return null
            val (prompt, cached, output, thoughts) = COUNTS.map { (_, wire) -> usage[wire]?.jsonPrimitive?.int ?: 0 }
            return TokenUsage(prompt, cached, output, thoughts)
        }

        fun fields(usage: TokenUsage?): String {
            val values = usage?.counts()?.map(Int::toString) ?: List(COUNTS.size) { NONE }
            return COUNTS.zip(values).joinToString(" ") { (names, value) -> "${names.first}=$value" }
        }
    }
}
