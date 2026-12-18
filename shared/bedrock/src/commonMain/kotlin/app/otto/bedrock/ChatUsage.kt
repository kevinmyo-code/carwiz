package app.otto.bedrock

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

data class ChatUsage(val prompt: Int, val cached: Int, val output: Int) {
    companion object {
        private const val NONE = "none"

        fun of(usage: JsonObject): ChatUsage = ChatUsage(
            prompt = usage.count("prompt_tokens"),
            cached = (usage["prompt_tokens_details"] as? JsonObject)?.count("cached_tokens") ?: 0,
            output = usage.count("completion_tokens"),
        )

        fun fields(usage: ChatUsage?): String =
            listOf("prompt_tokens" to usage?.prompt, "cached_tokens" to usage?.cached, "output_tokens" to usage?.output)
                .joinToString(" ") { (name, count) -> "$name=${count ?: NONE}" }

        private fun JsonObject.count(name: String): Int = (get(name) as? JsonPrimitive)?.intOrNull ?: 0
    }
}
