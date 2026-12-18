package app.otto.bedrock

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow

class FakeChatStream(private vararg val replies: String) : ChatStream {
    class Asked(val url: String, val headers: Map<String, String>, val body: String)

    val asked = mutableListOf<Asked>()
    val preconnected = mutableListOf<String>()
    var refusal: ChatRefused? = null

    override suspend fun preconnect(url: String) {
        preconnected += url
    }

    override fun lines(url: String, headers: Map<String, String>, body: String): Flow<String> = flow {
        val reply = replies[minOf(asked.size, replies.lastIndex)]
        asked += Asked(url, headers, body)
        refusal?.let { throw it }
        reply.lines().asFlow().collect { emit(it) }
    }
}
