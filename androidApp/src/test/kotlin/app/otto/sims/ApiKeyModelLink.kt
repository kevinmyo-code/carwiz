package app.otto.sims

import app.otto.voice.BodyPacking
import app.otto.voice.ModelLink
import kotlinx.coroutines.flow.Flow

class ApiKeyModelLink(private val link: ModelLink) : ModelLink by link {
    override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> {
        val key = headers.getValue(BEARER_HEADER).removePrefix(BEARER)
        return link.chunks(url, headers - BEARER_HEADER + (KEY_HEADER to key), body, packing)
    }

    private companion object {
        const val BEARER_HEADER = "Authorization"
        const val BEARER = "Bearer "
        const val KEY_HEADER = "x-api-key"
    }
}
