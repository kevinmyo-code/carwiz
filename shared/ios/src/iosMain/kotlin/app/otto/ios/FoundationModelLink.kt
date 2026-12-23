package app.otto.ios

import app.otto.voice.BodyPacking
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

internal class FoundationModelLink(private val http: FoundationHttp) : ModelLink {
    override suspend fun preconnect(url: String) {
        http.send(HttpRequest(url, "HEAD", emptyMap()))
    }

    override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> =
        http.chunks(HttpRequest(url, "POST", headers, body, packing = packing)).catch { failure ->
            throw if (failure is HttpRefused) ModelLinkRefused(failure.status, failure.body) else failure
        }
}
