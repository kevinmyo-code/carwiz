package app.otto.gemini

import app.otto.voice.DailyLimitReached
import app.otto.voice.VoiceLog
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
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
    private val log = LinkedBlockingQueue<String>()
    private val stream = OkHttpGeminiStream(client, GeminiRoute.Direct("fake-key", server.url("/").toString()), VoiceLog(log::put))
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
        assertNull(request.getHeader(GeminiRoute.TURN_HEADER))
    }

    @Test
    fun viaTheBackendTheCallGoesUnderGeminiWithItsTurnAndNoKey() = runBlocking {
        server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n"))
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-7"))
        relayed.events("gemini-test", body).toList()
        val request = received()
        assertEquals("/gemini/v1beta/models/gemini-test:streamGenerateContent?alt=sse", request.path)
        assertEquals("call-7", request.getHeader(GeminiRoute.TURN_HEADER))
        assertNull(request.getHeader("x-goog-api-key"))
    }

    @Test
    fun eachCallLogsItsTimingWithTheServersSteps() = runBlocking {
        server.enqueue(MockResponse().setHeader("server-timing", "admit;dur=2.0, upstream;dur=210.5").setBody("data: {\"n\": 1}\n\n"))
        stream.events("gemini-test", body).toList()
        val line = checkNotNull(log.poll(WAIT_S, TimeUnit.SECONDS))
        assertTrue(line.startsWith("gemini_call model=gemini-test status=200 connect_ms="), line)
        assertTrue(" headers_ms=" in line, line)
        assertTrue("first_event_ms=" in line && "total_ms=" in line, line)
        assertTrue(line.endsWith("server_timing=admit;dur=2.0,upstream;dur=210.5"), line)
    }

    @Test
    fun eachCallLogsTheTokensFromTheLastUsageGeminiSent() = runBlocking {
        val early = "data: {\"usageMetadata\": {\"promptTokenCount\": 1200}}\n\n"
        val last = "data: {\"usageMetadata\": {\"promptTokenCount\": 1200, \"cachedContentTokenCount\": 1024, " +
            "\"candidatesTokenCount\": 18, \"thoughtsTokenCount\": 40}}\n\n"
        server.enqueue(MockResponse().setBody(early + last))
        stream.events("gemini-test", body).toList()
        val line = checkNotNull(log.poll(WAIT_S, TimeUnit.SECONDS))
        assertTrue(" prompt_tokens=1200 cached_tokens=1024 output_tokens=18 thought_tokens=40 " in line, line)
    }

    @Test
    fun aCallWithNoUsageLogsItsTokensAsNone() = runBlocking {
        server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n"))
        stream.events("gemini-test", body).toList()
        val line = checkNotNull(log.poll(WAIT_S, TimeUnit.SECONDS))
        assertTrue(" prompt_tokens=none cached_tokens=none output_tokens=none thought_tokens=none " in line, line)
    }

    @Test
    fun aCountGeminiLeftOutOfItsUsageIsZero() = runBlocking {
        server.enqueue(MockResponse().setBody("data: {\"usageMetadata\": {\"promptTokenCount\": 900, \"candidatesTokenCount\": 7}}\n\n"))
        stream.events("gemini-test", body).toList()
        val line = checkNotNull(log.poll(WAIT_S, TimeUnit.SECONDS))
        assertTrue(" prompt_tokens=900 cached_tokens=0 output_tokens=7 thought_tokens=0 " in line, line)
    }

    @Test
    fun aRefusedRequestFailsWithItsCategoryAndNotTheBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(403).setBody("{\"error\": {\"message\": \"bad key fake-key\"}}"))
        val failed = assertFailsWith<GeminiFailed> { stream.events("gemini-test", body).toList() }
        assertEquals("gemini-test refused: server_error_auth", failed.message)
    }

    @Test
    fun theBackendRefusingSpeechAtTheDailyLimitIsTheLimitReached() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody(OVER_LIMIT))
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-7"))
        assertFailsWith<DailyLimitReached> { relayed.events("gemini-test", body).toList() }
        Unit
    }

    @Test
    fun theBackendRefusingTheTurnCountAtTheDailyLimitIsTheLimitReached() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody(OVER_LIMIT))
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-7"))
        assertFailsWith<DailyLimitReached> { relayed.countTurn() }
        Unit
    }

    @Test
    fun geminisOwnQuotaRelayedByTheBackendIsNotTheUsersDailyLimit() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{\"error\": {\"status\": \"RESOURCE_EXHAUSTED\"}}"))
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-7"))
        val failed = assertFailsWith<GeminiFailed> { relayed.events("gemini-test", body).toList() }
        assertEquals("gemini-test refused: server_error_quota", failed.message)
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
    fun aStreamCutAfterTheFirstEventDeliversThatEventBeforeTheFailure() = runBlocking {
        val first = "data: {\"n\": 1}\n\n"
        server.enqueue(
            MockResponse().setBody(first).setHeader("Content-Length", first.length * 2)
                .setBodyDelay(BODY_DELAY_MS, TimeUnit.MILLISECONDS).setSocketPolicy(SocketPolicy.DISCONNECT_AT_END),
        )
        val collector = Executors.newSingleThreadExecutor()
        try {
            val got = mutableListOf<JsonObject>()
            val collecting = async(collector.asCoroutineDispatcher()) { runCatching { stream.events("gemini-test", body).collect { got += it } } }
            received()
            collector.execute { Thread.sleep(BUSY_MS) }
            val ended = collecting.await()
            assertEquals(listOf("1"), got.map { it.getValue("n").jsonPrimitive.content })
            assertTrue(ended.exceptionOrNull() is IOException, ended.toString())
        } finally {
            collector.shutdownNow()
        }
    }

    @Test
    fun aWarmUpThatGetsNoAnswerStopsWhenItsCallerStops() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val warming = launch(Dispatchers.Default) { stream.warmUp() }
        delay(WARM_START_MS)
        withTimeout(QUICK_MS) { warming.cancelAndJoin() }
        assertEquals("HEAD", received().method)
    }

    @Test
    fun viaTheBackendSpeechOnATurnNotYetCountedCountsItFirst() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201).setBody("{}"))
        server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n"))
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-1"))
        relayed.countTurn()
        relayed.events(GeminiSpeechWire.MODEL, body).toList()
        val count = received()
        assertEquals("POST", count.method)
        assertEquals("/usage/turns", count.path)
        assertEquals("{\"turn_id\":\"call-1\"}", count.body.readUtf8())
        assertEquals("call-1", received().getHeader(GeminiRoute.TURN_HEADER))
    }

    @Test
    fun viaTheBackendATurnThatAModelRequestCountedIsNotCountedAgain() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n")) }
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-1"))
        relayed.events(GeminiTextRequest.MODEL, body).toList()
        relayed.countTurn()
        relayed.events(GeminiSpeechWire.MODEL, body).toList()
        assertEquals(2, server.requestCount)
        assertTrue(List(2) { received().path.orEmpty() }.none { it.startsWith("/usage") })
    }

    @Test
    fun aRefusedTurnCountFailsLoudly() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{}"))
        val relayed = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
        relayed.startTurn(GeminiTurn("call-1"))
        val failed = assertFailsWith<GeminiFailed> { relayed.countTurn() }
        assertEquals("turn count refused: server_error_quota", failed.message)
    }

    @Test
    fun aDirectCallNeverCountsATurn() = runBlocking {
        stream.startTurn(GeminiTurn("call-1"))
        stream.countTurn()
        assertEquals(0, server.requestCount)
    }

    @Test
    fun aRouteThatHandsOutATokenForEachCallSendsItAndNoTurn() = runBlocking {
        server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n"))
        val vertex = OkHttpGeminiStream(client, TokenRoute { GeminiCall(server.url("/v1/models/$it:streamGenerateContent?alt=sse").toString(), mapOf("Authorization" to "Bearer token-1")) }, VoiceLog {})
        vertex.startTurn(GeminiTurn("call-1"))
        vertex.events("gemini-test", body).toList()
        vertex.countTurn()
        val request = received()
        assertEquals("Bearer token-1", request.getHeader("Authorization"))
        assertNull(request.getHeader(GeminiRoute.TURN_HEADER))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun aRouteThatCannotGetItsTokenFailsTheCallBeforeAnyRequest() = runBlocking {
        val vertex = OkHttpGeminiStream(client, TokenRoute { throw IllegalStateException("no voice keys") }, VoiceLog {})
        assertEquals("no voice keys", assertFailsWith<IllegalStateException> { vertex.events("gemini-test", body).toList() }.message)
        assertEquals(0, server.requestCount)
    }

    private class TokenRoute(private val target: (String) -> GeminiCall) : GeminiStreamRoute {
        override val turnCountUrl: String? = null

        override suspend fun warmUpUrl() = error("not warmed in this test")

        override suspend fun call(model: String, turn: GeminiTurn?) = target(model)
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val WAIT_S = 5L
        const val SLOW_S = 20L
        const val QUICK_MS = 3_000L
        const val WARM_START_MS = 300L
        const val TAIL_BYTES = 400
        const val BODY_DELAY_MS = 300L
        const val BUSY_MS = 1_500L
        const val OVER_LIMIT = "{\"turns_today\": 40, \"daily_turn_limit\": 40}"
    }
}
