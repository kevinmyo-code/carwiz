package app.otto.backend

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer

class OkHttpFileTransfersTest {
    private val server = MockWebServer().apply { start() }
    private val folder = createTempDirectory("transfers").toFile()
    private val transfers = OkHttpFileTransfers(OkHttpClient())
    private val url = server.url("/builds/b").toString()
    private val pass = mapOf("Authorization" to "Bearer pass")

    @AfterTest
    fun stop() {
        server.shutdown()
        folder.deleteRecursively()
    }

    @Test
    fun aFileIsPutAsItIs() = runTest {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"error":"already_started"}"""))
        val photo = File(folder, "low-000.jpg").apply { writeBytes(byteArrayOf(-1, -40, -1, 0)) }
        val answer = transfers.send(photo.path, "$url/photos/low-000.jpg", pass)
        assertEquals(409 to """{"error":"already_started"}""", answer.status to answer.body)
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("PUT /builds/b/photos/low-000.jpg", "${sent.method} ${sent.path}")
        assertEquals("Bearer pass", sent.getHeader("Authorization"))
        assertEquals(photo.readBytes().toList(), sent.body.readByteArray().toList())
    }

    @Test
    fun aFetchedFileIsWrittenOnlyWhenItCame() = runTest {
        val into = File(folder, "car.zip")
        server.enqueue(MockResponse().setResponseCode(404).setBody("{}"))
        assertEquals(404, transfers.fetch(url, pass, into.path))
        assertFalse(into.exists())
        server.enqueue(MockResponse().setBody(Buffer().write(byteArrayOf(1, 2, 3))))
        assertEquals(200, transfers.fetch(url, pass, into.path))
        assertEquals(listOf<Byte>(1, 2, 3), into.readBytes().toList())
    }

    @Test
    fun aDroppedConnectionThrows() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertFailsWith<IOException> { transfers.fetch(url, pass, File(folder, "car.zip").path) }
    }
}
