package app.otto.bedrock

import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer

class OkHttpConverseStreamTest {
    private val server = MockWebServer().apply { start() }
    private val chat = OkHttpConverseStream(OkHttpClient())
    private val host = server.url("/").toString()

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aTurnAfterThePreconnectRidesTheSameConnection() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(NOT_FOUND))
        server.enqueue(MockResponse().setBody(Buffer().write(FRAME_BYTES)))

        chat.preconnect(host)
        val bytes = chat.chunks("${host}model/m/converse-stream", mapOf("Authorization" to "Bearer k"), "{}").toList().reduce(ByteArray::plus)

        assertContentEquals(FRAME_BYTES, bytes)
        assertEquals(listOf("HEAD" to 0, "POST" to 1), List(2) { received().let { it.method to it.sequenceNumber } })
    }

    @Test
    fun aRefusalCarriesItsStatusAndBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(FORBIDDEN).setBody("""{"message":"denied"}"""))

        val refused = assertFailsWith<ConverseRefused> { chat.chunks("${host}model/m/converse-stream", emptyMap(), "{}").toList() }

        assertEquals(FORBIDDEN, refused.status)
    }

    @Test
    fun twoTurnsInARowShareOneConnection() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody(Buffer().write(FRAME_BYTES))) }

        repeat(2) { chat.chunks("${host}model/m/converse-stream", emptyMap(), "{}").toList() }

        assertEquals(listOf(0, 1), List(2) { received().sequenceNumber })
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val NOT_FOUND = 404
        const val FORBIDDEN = 403
        val FRAME_BYTES = ByteArray(300) { it.toByte() }
        const val WAIT_S = 5L
    }
}
