package app.otto.bedrock

import kotlinx.coroutines.flow.Flow

interface ChatStream {
    suspend fun preconnect(url: String)

    fun lines(url: String, headers: Map<String, String>, body: String): Flow<String>
}

class ChatRefused(val status: Int, body: String) : Exception("bedrock answered $status: ${body.take(BODY_CHARS)}") {
    companion object {
        const val BODY_CHARS = 1_000
    }
}
