package app.otto.gemini

import app.otto.voice.DailyLimitReached
import app.otto.voice.VoiceLog
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.ByteString.Companion.encodeUtf8

class OkHttpLiveSocketsTest {
    private val server = MockWebServer().apply { start() }
    private val heard = LinkedBlockingQueue<String>()
    private val closedWith = LinkedBlockingQueue<Int>()
    private val serverClosing = LinkedBlockingQueue<Int>()
    private val refusedWith = LinkedBlockingQueue<Exception>()
    private val listener = object : LiveListener {
        override fun heard(text: String) {
            heard.put(text)
        }

        override fun closed(code: Int) {
            closedWith.put(code)
        }

        override fun refused(failure: Exception) {
            refusedWith.put(failure)
        }
    }
    private val live = OkHttpLiveSockets(OkHttpClient(), VoiceLog {})
    private val sockets = live.along(GeminiRoute.Direct("fake-key", liveHost = server.url("/").toString().replaceFirst("http", "ws")))

    @AfterTest
    fun stop() = server.shutdown()

    private fun serverThat(onOpen: (WebSocket) -> Unit) = server.enqueue(
        MockResponse().withWebSocketUpgrade(
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) = onOpen(webSocket)

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    serverClosing.put(code)
                    webSocket.close(code, null)
                }
            },
        ),
    )

    @Test
    fun theKeyRidesOnTheAddressAndTextAndBinaryFramesBothReachTheTurn() {
        serverThat {
            it.send("{\"setupComplete\": {}}")
            it.send("{\"serverContent\": {}}".encodeUtf8())
        }
        sockets.open(listener)
        assertEquals("{\"setupComplete\": {}}", heard.poll(WAIT_S, TimeUnit.SECONDS))
        assertEquals("{\"serverContent\": {}}", heard.poll(WAIT_S, TimeUnit.SECONDS))
        assertEquals("fake-key", received().requestUrl?.queryParameter("key"))
    }

    @Test
    fun viaTheBackendTheSocketOpensUnderGeminiWithNoKey() {
        serverThat {}
        live.along(GeminiRoute.ViaBackend(server.url("/").toString())).open(listener)
        val request = received()
        assertEquals("/gemini/${LiveTranscribeWire.PATH}", request.path)
        assertNull(request.requestUrl?.queryParameter("key"))
    }

    @Test
    fun aGivenAddressOpensAsItIs() {
        serverThat {}
        live.open(server.url("/${LiveTranscribeWire.CONSTRAINED_PATH}?access_token=auth_tokens%2Fabc").toString(), listener)
        val request = received()
        assertEquals("/${LiveTranscribeWire.CONSTRAINED_PATH}", request.requestUrl?.encodedPath)
        assertEquals("auth_tokens/abc", request.requestUrl?.queryParameter("access_token"))
    }

    @Test
    fun aServerCloseReachesTheTurnWithItsCode() {
        serverThat { it.close(SERVER_ERROR, "overloaded") }
        sockets.open(listener)
        assertEquals(SERVER_ERROR, closedWith.poll(WAIT_S, TimeUnit.SECONDS))
    }

    @Test
    fun closingAtHangUpSendsANormalClose() {
        serverThat {}
        val socket = sockets.open(listener)
        received()
        socket.close()
        assertEquals(NORMAL, serverClosing.poll(WAIT_S, TimeUnit.SECONDS))
    }

    @Test
    fun aRefusedUpgradeReachesTheTurnAsAFailureNamedByItsHttpStatus() {
        server.enqueue(MockResponse().setResponseCode(403))
        sockets.open(listener)
        assertEquals("speech to text refused: server_error_auth", refusedWith.poll(WAIT_S, TimeUnit.SECONDS)?.message)
    }

    @Test
    fun theBackendRefusingTheSocketAtTheDailyLimitIsTheLimitReached() {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{\"turns_today\": 40, \"daily_turn_limit\": 40}"))
        sockets.open(listener)
        assertIs<DailyLimitReached>(refusedWith.poll(WAIT_S, TimeUnit.SECONDS))
    }

    @Test
    fun anotherRefusalWithTheSameStatusIsNotTheDailyLimit() {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{\"error\": {\"status\": \"RESOURCE_EXHAUSTED\"}}"))
        sockets.open(listener)
        assertEquals("speech to text refused: server_error_quota", refusedWith.poll(WAIT_S, TimeUnit.SECONDS)?.message)
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val WAIT_S = 5L
        const val NORMAL = 1000
        const val SERVER_ERROR = 1011
    }
}
