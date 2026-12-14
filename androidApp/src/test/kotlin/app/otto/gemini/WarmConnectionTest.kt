package app.otto.gemini

import app.otto.voice.HomeWarmUp
import app.otto.voice.VoiceLog
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class WarmConnectionTest {
    private val server = MockWebServer().apply { start() }
    private val dns = SlowDns(server.hostName)
    private val base = OkHttpClient.Builder().dns(dns).build()
    private val route = GeminiRoute.ViaBackend("http://$HOST:${server.port}/")
    private val log = LinkedBlockingQueue<String>()

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun theGreetingAfterAHomeWarmUpRidesTheWarmConnectionAndConnectsFasterThanACallWithout() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(NO_CONTENT))
        repeat(2) { server.enqueue(MockResponse().setBody(EVENT)) }
        streamOver(base).warmUp()
        val warm = connectMsOf(streamOver(base.newBuilder().build()))
        val cold = connectMsOf(streamOver(base.newBuilder().connectionPool(ConnectionPool()).build()))
        assertEquals(listOf(0, 1, 0), List(3) { received().sequenceNumber })
        assertTrue(warm < SLOW_DNS_MS, "warm connect_ms=$warm")
        assertTrue(cold >= SLOW_DNS_MS, "cold connect_ms=$cold")
    }

    @Test
    fun aWarmConnectionTheServerHasClosedIsNotUsedAndTheCallConnectsAfresh() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(NO_CONTENT).setSocketPolicy(SocketPolicy.DISCONNECT_AT_END))
        server.enqueue(MockResponse().setBody(EVENT))
        streamOver(base).warmUp()
        val connectMs = connectMsOf(streamOver(base.newBuilder().build()))
        assertEquals(listOf(0, 0), List(2) { received().sequenceNumber })
        assertTrue(connectMs >= SLOW_DNS_MS, "connect_ms=$connectMs")
    }

    @Test
    fun aWarmUpWithNoNetworkFailsAndTheCallStillConnectsTheUsualWay() = runBlocking {
        server.enqueue(MockResponse().setBody(EVENT))
        dns.failNext = true
        assertFailsWith<UnknownHostException> { streamOver(base).warmUp() }
        val connectMs = connectMsOf(streamOver(base.newBuilder().build()))
        assertEquals(1, server.requestCount)
        assertTrue(connectMs >= SLOW_DNS_MS, "connect_ms=$connectMs")
    }

    @Test
    fun aHomeWarmUpTheServerRefusesWithUnauthorizedLogsTheStatusNotDone() {
        assertEquals("speech_warm failed reason=http_401", homeWarmUpLineFor(UNAUTHORIZED))
    }

    @Test
    fun aHomeWarmUpTheServerRefusesAsUnavailableLogsTheStatusNotDone() {
        assertEquals("speech_warm failed reason=http_503", homeWarmUpLineFor(UNAVAILABLE))
    }

    @Test
    fun aCallStartWarmUpTheServerRefusesThrowsNothingAndTheCallStillConnects() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(UNAVAILABLE))
        server.enqueue(MockResponse().setBody(EVENT))
        val stream = streamOver(base)
        GeminiTextToSpeech(stream, this) {}.warmUp()
        connectMsOf(stream)
        assertEquals(listOf("HEAD", "POST"), List(2) { received().method })
    }

    private fun homeWarmUpLineFor(status: Int): String {
        server.enqueue(MockResponse().setResponseCode(status))
        val preconnect = GeminiPreconnect(streamOver(base)) { true }
        HomeWarmUp(preconnect, CoroutineScope(Dispatchers.Unconfined), TimeSource.Monotonic, VoiceLog(log::put)).homeShown()
        return checkNotNull(log.poll(WAIT_S, TimeUnit.SECONDS)) { "the warm-up logged nothing" }
    }

    private fun streamOver(client: OkHttpClient) = OkHttpGeminiStream(client, route, VoiceLog(log::put))

    private suspend fun connectMsOf(stream: OkHttpGeminiStream): Long {
        log.clear()
        stream.events(GeminiSpeechWire.MODEL, JsonObject(emptyMap())).toList()
        val line = checkNotNull(log.poll(WAIT_S, TimeUnit.SECONDS)) { "the call logged no timing" }
        return checkNotNull(CONNECT_MS.find(line)) { line }.groupValues[1].toLong()
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private class SlowDns(private val serverHost: String) : Dns {
        @Volatile
        var failNext = false

        override fun lookup(hostname: String): List<InetAddress> {
            Thread.sleep(SLOW_DNS_MS)
            if (failNext) {
                failNext = false
                throw UnknownHostException(hostname)
            }
            return Dns.SYSTEM.lookup(serverHost)
        }
    }

    private companion object {
        const val HOST = "otto.test"
        const val SLOW_DNS_MS = 300L
        const val NO_CONTENT = 204
        const val UNAUTHORIZED = 401
        const val UNAVAILABLE = 503
        const val WAIT_S = 5L
        const val EVENT = "data: {\"n\": 1}\n\n"
        val CONNECT_MS = Regex("connect_ms=(\\d+)")
    }
}
