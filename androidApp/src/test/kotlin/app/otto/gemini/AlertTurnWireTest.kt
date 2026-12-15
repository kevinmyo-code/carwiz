package app.otto.gemini

import app.otto.voice.VoiceLog
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class AlertTurnWireTest {
    private val server = MockWebServer().apply { start() }
    private val relayed = OkHttpGeminiStream(OkHttpClient(), GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})
    private val body = JsonObject(emptyMap())

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun theModelAndSpeechRequestsOfAnAlertTurnNameTheAlertKindOnOneTurn() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n")) }
        relayed.startTurn(GeminiTurn("call-1-2", GeminiTurn.Kind.Alert))
        listOf(GeminiTextRequest.MODEL, GeminiSpeechWire.MODEL).forEach { relayed.events(it, body).toList() }
        repeat(2) {
            val request = received()
            assertEquals("call-1-2", request.getHeader(GeminiRoute.TURN_HEADER))
            assertEquals("alert", request.getHeader(GeminiRoute.TURN_KIND_HEADER))
        }
    }

    @Test
    fun aVoiceTurnNamesNoKind() = runBlocking {
        server.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n"))
        relayed.startTurn(GeminiTurn("call-1-1"))
        relayed.events(GeminiTextRequest.MODEL, body).toList()
        assertNull(received().getHeader(GeminiRoute.TURN_KIND_HEADER))
    }

    @Test
    fun theDirectRouteSendsNoTurnHeaders() {
        val headers = GeminiRoute.Direct("fake-key").headers(GeminiTurn("call-1-2", GeminiTurn.Kind.Alert))
        assertEquals(setOf("x-goog-api-key"), headers.keys)
    }

    @Test
    fun anAlertTurnRefusedAtTheAlertCapFailsAsAnAlertLimitAndNotTheDailyLimit() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{\"alert_turns_today\": 30, \"daily_alert_turn_limit\": 30}"))
        relayed.startTurn(GeminiTurn("call-1-2", GeminiTurn.Kind.Alert))
        val failed = assertFailsWith<GeminiFailed> { relayed.events(GeminiTextRequest.MODEL, body).toList() }
        assertEquals("${GeminiTextRequest.MODEL} refused: alert_turn_limit", failed.message)
        assertEquals(429, failed.status)
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val WAIT_S = 5L
    }
}
