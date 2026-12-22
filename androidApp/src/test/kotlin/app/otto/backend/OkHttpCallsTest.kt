package app.otto.backend

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class OkHttpCallsTest {
    private val server = MockWebServer().apply { start() }
    private val client = OkHttpClient()
    private val http = OkHttpCalls(client)
    private val root = server.url("/").toString()

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aJsonPostCarriesItsBodyAndJsonContentType() = runTest {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"ok":true}"""))
        val answer = http.send(HttpRequest(HttpMethod.Post, "${root}consults", json = """{"why":"asked"}"""))
        assertEquals(201 to """{"ok":true}""", answer.status to answer.body)
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("POST /consults", "${sent.method} ${sent.path}")
        assertEquals("application/json; charset=utf-8", sent.getHeader("Content-Type"))
        assertEquals("""{"why":"asked"}""", sent.body.readUtf8())
    }

    @Test
    fun aPutCarriesItsBody() = runTest {
        server.enqueue(MockResponse().setResponseCode(200))
        http.send(HttpRequest(HttpMethod.Put, "${root}diagnosis_outcomes/id-1", json = """{"result":"open"}"""))
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("PUT /diagnosis_outcomes/id-1", "${sent.method} ${sent.path}")
        assertEquals("""{"result":"open"}""", sent.body.readUtf8())
    }

    @Test
    fun aPostWithNoJsonSendsAnEmptyBody() = runTest {
        server.enqueue(MockResponse().setResponseCode(201))
        http.send(HttpRequest(HttpMethod.Post, "${root}installs"))
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("POST /installs", "${sent.method} ${sent.path}")
        assertEquals(0L, sent.bodySize)
    }

    @Test
    fun aDeleteCarriesItsHeaders() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        http.send(HttpRequest(HttpMethod.Delete, "${root}install", headers = mapOf(BearerHeader.header("old-token"))))
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("DELETE /install", "${sent.method} ${sent.path}")
        assertEquals("Bearer old-token", sent.getHeader("Authorization"))
    }

    @Test
    fun theQueryIsEncodedAsOkHttpEncodesAQueryParameter() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        http.send(HttpRequest(HttpMethod.Get, "${root}vehicle_knowledge", listOf("make" to "Ford", "model" to "F-150 Super Crew", "model_year" to "2013")))
        assertEquals("/vehicle_knowledge?make=Ford&model=F-150%20Super%20Crew&model_year=2013", checkNotNull(server.takeRequest(5, TimeUnit.SECONDS)).path)
    }

    @Test
    fun aRequestsReadTimeoutCutsASlowAnswer() = runTest {
        server.enqueue(MockResponse().setResponseCode(201).setHeadersDelay(2, TimeUnit.SECONDS))
        assertFailsWith<IOException> { http.send(HttpRequest(HttpMethod.Post, "${root}consults", json = "{}", readTimeout = 200.milliseconds)) }
    }

    @Test
    fun aLostConnectionFailsAsAnIoError() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertFailsWith<IOException> { http.send(HttpRequest(HttpMethod.Get, root)) }
    }

    @Test
    fun aStatusOnlyAnswerIsTheStatusEvenWhenTheBodyWouldNotRead() = runTest {
        server.enqueue(halfABody(201))
        val answer = http.send(HttpRequest(HttpMethod.Post, "${root}feedback", json = "{}", answer = AnswerUse.StatusOnly))
        assertEquals(201, answer.status)
    }

    @Test
    fun aBodyThatCannotBeReadFailsAsAnIoError() = runTest {
        server.enqueue(halfABody(201))
        assertFailsWith<IOException> { http.send(HttpRequest(HttpMethod.Post, "${root}installs")) }
    }

    private fun halfABody(status: Int) = MockResponse().setResponseCode(status).setBody("x".repeat(BIG_BODY)).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)

    @Test
    fun cancellingASendCancelsTheRequest() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201).setHeadersDelay(4, TimeUnit.SECONDS))
        val sending = launch(Dispatchers.IO) { http.send(HttpRequest(HttpMethod.Post, "${root}consults", json = "{}", readTimeout = 40_000.milliseconds)) }
        checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals(1, client.dispatcher.runningCallsCount())
        sending.cancelAndJoin()
        withTimeout(1_000) { while (client.dispatcher.runningCallsCount() > 0) delay(20) }
    }

    private companion object {
        const val BIG_BODY = 64 * 1024
    }
}
