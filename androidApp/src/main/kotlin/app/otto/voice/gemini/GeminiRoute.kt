package app.otto.voice.gemini

import okhttp3.Request

sealed interface GeminiRoute {
    val warmUpUrl: String
    val liveUrl: String

    fun streamUrl(model: String): String

    fun sign(request: Request.Builder, turn: String?): Request.Builder

    class Direct(private val key: String, private val host: String = HOST, private val liveHost: String = LIVE_HOST) : GeminiRoute {
        override val warmUpUrl = host
        override val liveUrl get() = LiveTranscribeWire.url(key, "$liveHost${LiveTranscribeWire.PATH}")

        override fun streamUrl(model: String) = "$host${streamPath(model)}"

        override fun sign(request: Request.Builder, turn: String?): Request.Builder = request.header("x-goog-api-key", key)
    }

    class ViaBackend(backend: String) : GeminiRoute {
        private val root = "${backend.trimEnd('/')}/gemini/"
        override val warmUpUrl = root
        override val liveUrl = "${root.replaceFirst("http", "ws")}${LiveTranscribeWire.PATH}"

        override fun streamUrl(model: String) = "$root${streamPath(model)}"

        override fun sign(request: Request.Builder, turn: String?): Request.Builder = turn?.let { request.header(TURN_HEADER, it) } ?: request
    }

    companion object {
        const val TURN_HEADER = "X-Otto-Turn"
        private const val HOST = "https://generativelanguage.googleapis.com/"
        private const val LIVE_HOST = "wss://generativelanguage.googleapis.com/"

        fun of(backend: String, key: String): GeminiRoute? = when {
            backend.isNotBlank() -> ViaBackend(backend)
            key.isNotBlank() -> Direct(key)
            else -> null
        }

        private fun streamPath(model: String) = "v1beta/models/$model:streamGenerateContent?alt=sse"
    }
}
