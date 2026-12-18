package app.otto.gemini

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

sealed interface GeminiRoute : GeminiStreamRoute {
    val liveUrl: String

    fun streamUrl(model: String): String

    fun headers(turn: GeminiTurn?): Map<String, String>

    override suspend fun call(model: String, turn: GeminiTurn?): GeminiCall = GeminiCall(streamUrl(model), headers(turn))

    class Direct(private val key: String, private val host: String = HOST, private val liveHost: String = LIVE_HOST) : GeminiRoute {
        override suspend fun warmUpUrl() = host
        override val liveUrl get() = LiveTranscribeWire.url(key, "$liveHost${LiveTranscribeWire.PATH}")
        override val turnCountUrl: String? = null

        override fun streamUrl(model: String) = "$host${streamPath(model)}"

        override fun headers(turn: GeminiTurn?): Map<String, String> = mapOf("x-goog-api-key" to key)
    }

    class ViaBackend(val backend: String) : GeminiRoute {
        private val root = "${backend.trimEnd('/')}/gemini/"
        override suspend fun warmUpUrl() = root
        override val liveUrl = "${root.replaceFirst("http", "ws")}${LiveTranscribeWire.PATH}"
        override val turnCountUrl = "${backend.trimEnd('/')}/usage/turns"

        override fun streamUrl(model: String) = "$root${streamPath(model)}"

        override fun headers(turn: GeminiTurn?): Map<String, String> = turn?.let { mapOf(TURN_HEADER to it.id) + kindHeader(it.kind) }.orEmpty()
    }

    companion object {
        const val TURN_HEADER = "X-Otto-Turn"
        const val TURN_KIND_HEADER = "X-Otto-Turn-Kind"
        private const val ALERT_KIND = "alert"
        private const val DISTIL_KIND = "distil"
        private const val HOST = "https://generativelanguage.googleapis.com/"
        private const val LIVE_HOST = "wss://generativelanguage.googleapis.com/"

        fun turnCountBody(turn: String): String = buildJsonObject { put("turn_id", turn) }.toString()

        fun of(backend: String, key: String): GeminiRoute? = when {
            backend.isNotBlank() -> ViaBackend(backend)
            key.isNotBlank() -> Direct(key)
            else -> null
        }

        private fun kindHeader(kind: GeminiTurn.Kind): Map<String, String> = when (kind) {
            GeminiTurn.Kind.User -> emptyMap()
            GeminiTurn.Kind.Alert -> mapOf(TURN_KIND_HEADER to ALERT_KIND)
            GeminiTurn.Kind.Distil -> mapOf(TURN_KIND_HEADER to DISTIL_KIND)
        }

        private fun streamPath(model: String) = "v1beta/models/$model:streamGenerateContent?alt=sse"
    }
}
