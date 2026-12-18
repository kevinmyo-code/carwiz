package app.otto.ios

import app.otto.bedrock.ConverseRefused
import app.otto.bedrock.ConverseStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

internal class FoundationConverseStream(private val http: FoundationHttp) : ConverseStream {
    override suspend fun preconnect(url: String) {
        http.send(HttpRequest(url, "HEAD", emptyMap()))
    }

    override fun chunks(url: String, headers: Map<String, String>, body: String): Flow<ByteArray> =
        http.chunks(HttpRequest(url, "POST", headers, body)).catch { failure ->
            throw if (failure is HttpRefused) ConverseRefused(failure.status, failure.body) else failure
        }
}
