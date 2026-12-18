package app.otto.gemini

import app.otto.voice.DailyLimitReached
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class TokenLiveSocketsTest {
    private val token = CompletableDeferred<String>()
    private val urls = mutableListOf<String>()
    private val opened = mutableListOf<FakeLiveSocket>()
    private val listener = HeardLiveListener()

    private fun TestScope.sockets() = TokenLiveSockets({ token.await() }, backgroundScope) { url, listener ->
        urls += url
        FakeLiveSocket(listener).also { opened += it }
    }

    @Test
    fun textsSentBeforeTheTokenArrivesReachTheSocketInOrderAtTheConstrainedAddress() = runTest {
        val socket = sockets().open(listener)
        assertTrue(socket.send("""{"first":1}"""))
        assertTrue(socket.send("""{"second":2}"""))
        runCurrent()
        assertTrue(opened.isEmpty())

        token.complete("auth_tokens/abc")
        runCurrent()
        socket.send("""{"third":3}""")

        assertEquals(listOf(LiveTranscribeWire.constrainedUrl("auth_tokens/abc")), urls)
        assertEquals(listOf("first", "second", "third"), opened.single().sent.map { it.keys.single() })
    }

    @Test
    fun aSocketClosedBeforeTheTokenArrivesNeverOpens() = runTest {
        val socket = sockets().open(listener)
        runCurrent()

        socket.close()
        token.complete("auth_tokens/abc")
        runCurrent()

        assertTrue(opened.isEmpty())
        assertFalse(socket.send("""{"late":1}"""))
        assertTrue(listener.refusals.isEmpty())
    }

    @Test
    fun closingAfterTheTokenClosesTheRealSocket() = runTest {
        token.complete("auth_tokens/abc")
        val socket = sockets().open(listener)
        runCurrent()

        socket.close()

        assertTrue(opened.single().closed)
    }

    @Test
    fun aRefusedTokenReachesTheListenerAsItIs() = runTest {
        val limit = DailyLimitReached()
        val socket = sockets().open(listener)

        token.completeExceptionally(limit)
        runCurrent()

        assertSame(limit, listener.refusals.single())
        assertTrue(opened.isEmpty())
        socket.close()
    }

    @Test
    fun theRealSocketTalksToTheTurnsOwnListener() = runTest {
        token.complete("auth_tokens/abc")
        sockets().open(listener)
        runCurrent()

        opened.single().drop(1011)

        assertEquals(listOf(1011), listener.closes)
    }

    private class HeardLiveListener : LiveListener {
        val refusals = mutableListOf<Exception>()
        val closes = mutableListOf<Int>()

        override fun heard(text: String) = Unit

        override fun closed(code: Int) {
            closes += code
        }

        override fun refused(failure: Exception) {
            refusals += failure
        }
    }
}
