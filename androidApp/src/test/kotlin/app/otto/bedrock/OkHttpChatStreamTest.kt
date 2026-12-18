package app.otto.bedrock

import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class OkHttpChatStreamTest {
    private val server = MockWebServer().apply { start() }
    private val chat = OkHttpChatStream(OkHttpClient())
    private val host = server.url("/").toString()

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aTurnAfterThePreconnectRidesTheSameConnection() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(NOT_FOUND))
        server.enqueue(MockResponse().setBody("data: {}\n\ndata: [DONE]\n\n"))

        chat.preconnect(host)
        val lines = chat.lines("${host}openai/v1/chat/completions", mapOf("Authorization" to "Bearer k"), "{}").toList()

        assertEquals(listOf("data: {}", "", "data: [DONE]", ""), lines)
        assertEquals(listOf("HEAD" to 0, "POST" to 1), List(2) { received().let { it.method to it.sequenceNumber } })
    }

    @Test
    fun twoTurnsInARowShareOneConnection() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody("data: [DONE]\n\n")) }

        repeat(2) { chat.lines("${host}openai/v1/chat/completions", emptyMap(), "{}").toList() }

        assertEquals(listOf(0, 1), List(2) { received().sequenceNumber })
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val NOT_FOUND = 404
        const val WAIT_S = 5L
    }
}
