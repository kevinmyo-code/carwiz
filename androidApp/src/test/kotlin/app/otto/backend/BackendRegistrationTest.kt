package app.otto.backend

import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class BackendRegistrationTest {
    private val server = MockWebServer().apply { start() }
    private val registration = BackendRegistration(OkHttpClient(), server.url("/").toString())

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun registeringPostsToInstallsAndReturnsTheToken() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"install_id": "abc", "token": "fresh-token"}"""))
        assertEquals("fresh-token", registration.register())
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("POST /installs", "${request.method} ${request.path}")
    }

    @Test
    fun aRefusalOrAnAnswerWithoutATokenFailsAsAnIoError() {
        listOf(
            MockResponse().setResponseCode(503),
            MockResponse().setResponseCode(201).setBody("""{"install_id": "abc"}"""),
            MockResponse().setResponseCode(201).setBody("<html>"),
            MockResponse().setResponseCode(201).setBody("[]"),
        ).forEach { answer ->
            server.enqueue(answer)
            assertFailsWith<BackendRefused> { registration.register() }
        }
    }
}
