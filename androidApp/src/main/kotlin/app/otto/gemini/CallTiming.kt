package app.otto.gemini

import kotlinx.serialization.json.JsonObject
import okhttp3.Response

class CallTiming(private val model: String, private val response: Response, private val askedAtMs: Long) {
    private var firstEventMs: Long? = null
    private var usage: TokenUsage? = null

    fun event(event: JsonObject) {
        if (firstEventMs == null) firstEventMs = sinceSent()
        usage = TokenUsage.of(event) ?: usage
    }

    fun line(): String {
        val connectMs = response.sentRequestAtMillis - askedAtMs
        val headersMs = response.receivedResponseAtMillis - response.sentRequestAtMillis
        val server = response.header(SERVER_TIMING)?.replace(" ", "") ?: "none"
        return "gemini_call model=$model status=${response.code} connect_ms=$connectMs headers_ms=$headersMs " +
            "first_event_ms=${firstEventMs ?: "none"} total_ms=${sinceSent()} ${TokenUsage.fields(usage)} server_timing=$server"
    }

    private fun sinceSent() = System.currentTimeMillis() - response.sentRequestAtMillis

    private companion object {
        const val SERVER_TIMING = "server-timing"
    }
}
