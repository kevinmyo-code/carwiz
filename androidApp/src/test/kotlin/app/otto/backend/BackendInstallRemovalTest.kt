package app.otto.backend

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class BackendInstallRemovalTest {
    private val server = MockWebServer().apply { start() }
    private val removal = BackendInstallRemoval(OkHttpClient(), server.url("/").toString())

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun removingDeletesTheInstallWithItsToken() {
        server.enqueue(MockResponse().setResponseCode(204))
        removal.remove("old-token")
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("DELETE /install", "${request.method} ${request.path}")
        assertEquals("Bearer old-token", request.getHeader("Authorization"))
    }

    @Test
    fun anUnknownTokenMeansTheInstallIsAlreadyGone() {
        server.enqueue(MockResponse().setResponseCode(401))
        removal.remove("deleted-token")
    }

    @Test
    fun aServerErrorOrALostConnectionFailsAsAnIoError() {
        listOf(
            MockResponse().setResponseCode(503),
            MockResponse().setResponseCode(500),
            MockResponse().setResponseCode(404),
            MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START),
        ).forEach { answer ->
            server.enqueue(answer)
            assertFailsWith<IOException> { removal.remove("old-token") }
        }
    }
}
