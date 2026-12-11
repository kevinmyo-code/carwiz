package app.otto.voice.gemini

import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class OkHttpGeminiStreamTest {
    private val server = MockWebServer().apply { start() }
    private val client = OkHttpClient.Builder().readTimeout(SLOW_S, TimeUnit.SECONDS).build()
    private val stream = OkHttpGeminiStream(client, "fake-key", server.url("/").toString())
    private val body = JsonObject(emptyMap())

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun eventsStreamFromTheSseBodyAndTheKeyRidesInAHeader() = runBlocking {
        server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n: keep-alive\ndata: {\"n\": 2}\n\n"))
        val events = stream.events("gemini-test", body).toList()
        assertEquals(listOf("1", "2"), events.map { it.getValue("n").jsonPrimitive.content })
        val request = received()
        assertEquals("/v1beta/models/gemini-test:streamGenerateContent?alt=sse", request.path)
        assertEquals("fake-key", request.getHeader("x-goog-api-key"))
    }

    @Test
    fun aRefusedRequestFailsWithItsCategoryAndNotTheBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(403).setBody("{\"error\": {\"message\": \"bad key fake-key\"}}"))
        val failed = assertFailsWith<GeminiFailed> { stream.events("gemini-test", body).toList() }
        assertEquals("gemini-test refused: server_error_auth", failed.message)
    }

    @Test
    fun stoppingTheStreamMidBodyCancelsTheCallQuietly() = runBlocking {
        val first = "data: {\"n\": 1}\n\n"
        server.enqueue(MockResponse().setBody(first + ": " + "x".repeat(TAIL_BYTES) + "\n").throttleBody(first.length.toLong(), 1, TimeUnit.SECONDS))
        val got = Channel<JsonObject>(Channel.UNLIMITED)
        val streaming = launch(Dispatchers.Default) { stream.events("gemini-test", body).collect { got.send(it) } }
        withTimeout(QUICK_MS) { got.receive() }
        withTimeout(QUICK_MS) { streaming.cancelAndJoin() }
    }

    @Test
    fun aWarmUpThatGetsNoAnswerStopsWhenItsCallerStops() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val warming = launch(Dispatchers.Default) { stream.warmUp() }
        delay(WARM_START_MS)
        withTimeout(QUICK_MS) { warming.cancelAndJoin() }
        assertEquals("HEAD", received().method)
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val WAIT_S = 5L
        const val SLOW_S = 20L
        const val QUICK_MS = 3_000L
        const val WARM_START_MS = 300L
        const val TAIL_BYTES = 400
    }
}
