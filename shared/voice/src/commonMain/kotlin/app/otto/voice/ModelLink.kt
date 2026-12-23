package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface ModelLink {
    suspend fun preconnect(url: String)

    fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking = BodyPacking.Plain): Flow<ByteArray>
}

enum class BodyPacking { Plain, Gzip }

class ModelLinkRefused(val status: Int, body: String) : Exception("the model's server answered $status: ${body.take(BODY_CHARS)}") {
    companion object {
        const val BODY_CHARS = 1_000
    }
}
