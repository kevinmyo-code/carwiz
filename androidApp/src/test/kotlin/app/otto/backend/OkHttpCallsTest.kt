package app.otto.backend

import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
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
import okhttp3.Dispatcher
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
    fun cancellingASendCancelsTheRequest() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201).setHeadersDelay(4, TimeUnit.SECONDS))
        val sending = launch(Dispatchers.IO) { http.send(HttpRequest(HttpMethod.Post, "${root}consults", json = "{}", readTimeout = 40_000.milliseconds)) }
        checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals(1, client.dispatcher.runningCallsCount())
        sending.cancelAndJoin()
        withTimeout(1_000) { while (client.dispatcher.runningCallsCount() > 0) delay(20) }
    }

    private fun cutOffBody(status: Int) = server.enqueue(MockResponse().setResponseCode(status).setBody("x".repeat(64 * 1024)).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY))

    @Test
    fun aBodyCutOffAfterTheStatusKeepsTheStatusAndFailsOnlyTheBodyRead() = runTest {
        cutOffBody(201)
        val answer = http.send(HttpRequest(HttpMethod.Post, "${root}feedback", json = "{}"))
        assertEquals(201, answer.status)
        assertFailsWith<IOException> { answer.body }
    }

    @Test
    fun feedbackAnsweredCreatedIsSentWhenItsBodyIsCutOff() = runTest {
        cutOffBody(201)
        assertEquals(FeedbackSent.Sent, BackendFeedbackBox(http, root, "0.4.1", Platform.Android).send(Feedback.Suggestion("Show fuel economy.", "show my fuel economy")))
    }

    @Test
    fun aConsultWhoseBodyIsCutOffFailsAsAnIoErrorInsteadOfHanging() = runBlocking<Unit> {
        cutOffBody(201)
        val request = ConsultRequest(ConsultWhy.OfferAfterCodes, "Why does it shake?", "Civic", listOf("P0301"), "Car: Civic.")
        withTimeout(5_000) { assertFailsWith<IOException> { BackendConsultant(http, root).consult(request) } }
    }

    @Test
    fun registrationOnItsOwnDispatcherFinishesWhileTheCallsWaitingForItHoldEverySlot() = runBlocking {
        val shared = OkHttpClient.Builder().dispatcher(Dispatcher().apply { maxRequestsPerHost = 1 }).build()
        val token = InstallToken(MemoryTokenStore()) { BackendRegistration(OkHttpCalls.onOwnDispatcher(shared), root).register() }
        val bearing = OkHttpCalls(shared.newBuilder().addInterceptor(InstallBearer(token)).build())
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"token":"fresh-token"}"""))
        server.enqueue(MockResponse().setResponseCode(404))
        val answer = withTimeout(5_000) { bearing.send(HttpRequest(HttpMethod.Get, "${root}vehicle_knowledge")) }
        assertEquals(404, answer.status)
    }
}
