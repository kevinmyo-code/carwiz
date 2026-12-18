package app.otto.ios

import app.otto.bedrock.ChatRefused
import app.otto.bedrock.ChatStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

internal class FoundationChatStream(private val http: FoundationHttp) : ChatStream {
    override suspend fun preconnect(url: String) {
        http.send(HttpRequest(url, "HEAD", emptyMap()))
    }

    override fun lines(url: String, headers: Map<String, String>, body: String): Flow<String> =
        http.lines(HttpRequest(url, "POST", headers, body)).catch { failure ->
            throw if (failure is HttpRefused) ChatRefused(failure.status, failure.body) else failure
        }
}
