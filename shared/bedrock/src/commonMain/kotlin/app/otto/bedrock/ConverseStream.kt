package app.otto.bedrock

import kotlinx.coroutines.flow.Flow

interface ConverseStream {
    suspend fun preconnect(url: String)

    fun chunks(url: String, headers: Map<String, String>, body: String): Flow<ByteArray>
}

class ConverseRefused(val status: Int, body: String) : Exception("bedrock answered $status: ${body.take(BODY_CHARS)}") {
    companion object {
        const val BODY_CHARS = 1_000
    }
}
