package app.otto.voice

data class ModelUsage(val prompt: Int, val cached: Int, val cacheWrite: Int, val output: Int) {
    companion object {
        private const val NONE = "none"

        fun fields(usage: ModelUsage?): String =
            listOf("prompt_tokens" to usage?.prompt, "cached_tokens" to usage?.cached, "cache_write_tokens" to usage?.cacheWrite, "output_tokens" to usage?.output)
                .joinToString(" ") { (name, count) -> "$name=${count ?: NONE}" }
    }
}
