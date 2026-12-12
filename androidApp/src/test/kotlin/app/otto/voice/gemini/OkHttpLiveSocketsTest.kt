package app.otto.voice.gemini

import app.otto.voice.VoiceLog
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
    private val listener = object : LiveListener {
        override fun heard(text: String) {
            heard.put(text)
        }

        override fun closed(code: Int) {
            closedWith.put(code)
        }
    }
    private val sockets = OkHttpLiveSockets(OkHttpClient(), GeminiRoute.Direct("fake-key", liveHost = server.url("/").toString().replaceFirst("http", "ws")), VoiceLog {})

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
        OkHttpLiveSockets(OkHttpClient(), GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {}).open(listener)
        val request = received()
        assertEquals("/gemini/${LiveTranscribeWire.PATH}", request.path)
        assertNull(request.requestUrl?.queryParameter("key"))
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
    fun aRefusedUpgradeReachesTheTurnAsItsHttpStatus() {
        server.enqueue(MockResponse().setResponseCode(403))
        sockets.open(listener)
        assertEquals(403, closedWith.poll(WAIT_S, TimeUnit.SECONDS))
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val WAIT_S = 5L
        const val NORMAL = 1000
        const val SERVER_ERROR = 1011
    }
}
