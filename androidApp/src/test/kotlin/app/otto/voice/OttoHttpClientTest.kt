package app.otto.voice

import java.net.InetAddress
import java.net.Socket
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class OttoHttpClientTest {
    private val server = MockWebServer().apply { start() }
    private val request = Request.Builder().url(server.url("/")).build()

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aCallOpensItsSocketWithNoDelay() {
        server.enqueue(MockResponse())
        val (client, opened) = watched(ottoHttpClient())

        client.newCall(request).execute().close()

        assertTrue(opened.single().tcpNoDelay)
    }

    @Test
    fun aWebSocketFromADerivedClientOpensItsSocketWithNoDelay() {
        server.enqueue(MockResponse().withWebSocketUpgrade(object : WebSocketListener() {}))
        val (client, opened) = watched(ottoHttpClient().newBuilder().readTimeout(0, TimeUnit.SECONDS).build())
        val open = CompletableFuture<Unit>()

        val webSocket = client.newWebSocket(request, OpenOrFailed(open))
        open.get(WAIT_S, TimeUnit.SECONDS)

        assertTrue(opened.single().tcpNoDelay)
        webSocket.cancel()
    }

    private fun watched(client: OkHttpClient): Pair<OkHttpClient, List<Socket>> {
        val sockets = WatchedSockets(client.socketFactory)
        return client.newBuilder().socketFactory(sockets).build() to sockets.opened
    }

    private class OpenOrFailed(private val open: CompletableFuture<Unit>) : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            open.complete(Unit)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            open.completeExceptionally(t)
        }
    }

    private class WatchedSockets(private val real: SocketFactory) : SocketFactory() {
        val opened = CopyOnWriteArrayList<Socket>()

        override fun createSocket(): Socket = real.createSocket().also(opened::add)

        override fun createSocket(host: String, port: Int): Socket = unused()

        override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket = unused()

        override fun createSocket(host: InetAddress, port: Int): Socket = unused()

        override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket = unused()

        private fun unused(): Nothing = error("OkHttp opens its sockets without an address")
    }

    private companion object {
        const val WAIT_S = 5L
    }
}
