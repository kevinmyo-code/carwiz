package app.otto.voice.gemini

import okhttp3.Response

class CallTiming(private val model: String, private val response: Response) {
    private var firstEventMs: Long? = null

    fun event() {
        if (firstEventMs == null) firstEventMs = sinceSent()
    }

    fun line(): String {
        val headersMs = response.receivedResponseAtMillis - response.sentRequestAtMillis
        val server = response.header(SERVER_TIMING)?.replace(" ", "") ?: "none"
        return "gemini_call model=$model status=${response.code} headers_ms=$headersMs " +
            "first_event_ms=${firstEventMs ?: "none"} total_ms=${sinceSent()} server_timing=$server"
    }

    private fun sinceSent() = System.currentTimeMillis() - response.sentRequestAtMillis

    private companion object {
        const val SERVER_TIMING = "server-timing"
    }
}
