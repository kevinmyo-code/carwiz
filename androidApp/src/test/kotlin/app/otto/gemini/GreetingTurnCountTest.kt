package app.otto.gemini

import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest

class GreetingTurnCountTest {
    private val counts = CopyOnWriteArrayList<String>()
    private val spokenTurns = CopyOnWriteArrayList<String?>()
    private val server = MockWebServer().apply {
        dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/usage/turns" -> {
                    counts += request.body.readUtf8()
                    MockResponse().setResponseCode(201).setBody("{}").setHeadersDelay(SLOW_COUNT_MS, TimeUnit.MILLISECONDS)
                }
                else -> {
                    spokenTurns += request.getHeader(GeminiRoute.TURN_HEADER)
                    MockResponse().setBody(Fixtures.text("tts/speech.sse"))
                }
            }
        }
        start()
    }
    private val client = OkHttpClient.Builder().readTimeout(SLOW_S, TimeUnit.SECONDS).build()
    private val stream = OkHttpGeminiStream(client, GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog {})

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aSlowTurnCountDoesNotHoldBackTheGreetingAndIsSentOnceForTheCallsFirstTurn() = runBlocking {
        stream.startTurn(GeminiTurn("call-1"))
        val speech = GeminiTextToSpeech(stream, this) {}
        val started = TimeSource.Monotonic.markNow()
        var firstAudioMs: Long? = null
        speech.speak("Hi, this is Otto.", Tone.Advisor).collect { if (firstAudioMs == null) firstAudioMs = started.elapsedNow().inWholeMilliseconds }
        speech.speak("Let's set up your car.", Tone.Advisor).toList()
        speech.speak("What do you drive?", Tone.Advisor).toList()

        assertTrue(checkNotNull(firstAudioMs) < SLOW_COUNT_MS, "first audio after $firstAudioMs ms")
        assertEquals(listOf("{\"turn_id\":\"call-1\"}"), counts)
        assertEquals(listOf<String?>("call-1", "call-1", "call-1"), spokenTurns)
    }

    private companion object {
        const val SLOW_COUNT_MS = 2_000L
        const val SLOW_S = 20L
    }
}
