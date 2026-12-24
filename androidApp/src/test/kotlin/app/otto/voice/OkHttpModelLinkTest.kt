package app.otto.voice

import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import okio.GzipSource
import okio.buffer

class OkHttpModelLinkTest {
    private val server = MockWebServer().apply { start() }
    private val link = OkHttpModelLink(OkHttpClient())
    private val host = server.url("/").toString()

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aTurnAfterThePreconnectRidesTheSameConnection() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(NOT_FOUND))
        server.enqueue(MockResponse().setBody(Buffer().write(FRAME_BYTES)))

        link.preconnect(host)
        val bytes = link.chunks("${host}model/m/converse-stream", mapOf("Authorization" to "Bearer k"), "{}").toList().reduce(ByteArray::plus)

        assertContentEquals(FRAME_BYTES, bytes)
        assertEquals(listOf("HEAD" to 0, "POST" to 1), List(2) { received().let { it.method to it.sequenceNumber } })
    }

    @Test
    fun aRefusalCarriesItsStatusAndBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(FORBIDDEN).setBody("""{"message":"denied"}"""))

        val refused = assertFailsWith<ModelLinkRefused> { link.chunks("${host}model/m/converse-stream", emptyMap(), "{}").toList() }

        assertEquals(FORBIDDEN, refused.status)
    }

    @Test
    fun twoTurnsInARowShareOneConnection() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody(Buffer().write(FRAME_BYTES))) }

        repeat(2) { link.chunks("${host}model/m/converse-stream", emptyMap(), "{}").toList() }

        assertEquals(listOf(0, 1), List(2) { received().sequenceNumber })
    }

    @Test
    fun aGzipBodyArrivesSmallerAndUnzipsToTheTextThatWasGiven() = runBlocking {
        server.enqueue(MockResponse())

        link.chunks(host, emptyMap(), LONG_TEXT, BodyPacking.Gzip).toList()

        val sent = received()
        assertEquals("gzip", sent.getHeader("Content-Encoding"))
        assertEquals("${sent.bodySize}", sent.getHeader("Content-Length"))
        assertTrue(sent.bodySize < LONG_TEXT.encodeToByteArray().size, "sent ${sent.bodySize} bytes")
        assertEquals(LONG_TEXT, GzipSource(sent.body).buffer().readUtf8())
    }

    @Test
    fun aPlainBodyArrivesAsGivenWithNoContentEncoding() = runBlocking {
        server.enqueue(MockResponse())

        link.chunks(host, emptyMap(), LONG_TEXT, BodyPacking.Plain).toList()

        val sent = received()
        assertEquals(null, sent.getHeader("Content-Encoding"))
        assertEquals(LONG_TEXT, sent.body.readUtf8())
    }

    @Test
    fun aReplyAskedForUncompressedIsNotAskedForInGzip() = runBlocking {
        server.enqueue(MockResponse())

        link.chunks(host, mapOf("Accept-Encoding" to "identity"), "{}").toList()

        assertEquals(listOf("identity"), received().headers.values("Accept-Encoding"))
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val NOT_FOUND = 404
        const val FORBIDDEN = 403
        val FRAME_BYTES = ByteArray(300) { it.toByte() }
        const val WAIT_S = 5L
        val LONG_TEXT = List(1_000) { """{"line":$it,"said":"Il fait 90 °C, ça va? 🚗"}""" }.joinToString(",", "[", "]")
    }
}
