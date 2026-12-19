package app.otto.gemini

import app.otto.model.CarId
import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryKind
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.VoiceLog
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class DistilWireTest {
    private val server = MockWebServer().apply { start() }
    private val log = mutableListOf<String>()
    private val call = PastCall(
        started = Instant.parse("2026-12-15T09:00:00Z"),
        car = "GTI",
        length = 2.minutes,
        lines = listOf(PastLine.Said(Who.User, "My car shakes above 60 on the highway", 1.seconds), PastLine.Said(Who.Otto, "How long has it done that?", 4.seconds), PastLine.Said(Who.User, "A week", 8.seconds)),
        garageCar = PastCallCar.Own(CarId("gti")),
    )

    private val wire = OkHttpGeminiStream(OkHttpClient(), GeminiRoute.ViaBackend(server.url("/").toString()), VoiceLog { log += it })

    private fun distiller(wait: kotlin.time.Duration = GeminiCallDistiller.WAIT, stream: GeminiStream = wire) = GeminiCallDistiller(stream, VoiceLog { log += it }, wait)

    private fun answering(text: String) = MockResponse().setBody("data: ${sse(text)}\n\n")

    private fun sse(text: String) = buildJsonObject {
        putJsonArray("candidates") { addJsonObject { putJsonObject("content") { putJsonArray("parts") { addJsonObject { put("text", text) } } } } }
    }

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aDistilIsOneModelRequestThatNamesTheDistilKindAndNeverCountsAVoiceTurn() = runBlocking {
        server.enqueue(answering("""{"note": "Asked about a shake", "changes": [{"action": "learn", "kind": "issue", "text": "Shakes above 60 mph on the highway"}]}"""))
        val distilled = distiller().distill(call, emptyList(), emptyList())
        assertEquals(Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"))), distilled)
        val request = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS))
        assertEquals("/gemini/v1beta/models/${GeminiTextRequest.MODEL}:streamGenerateContent?alt=sse", request.path)
        assertEquals("distil-${call.started.toEpochMilliseconds()}", request.getHeader(GeminiRoute.TURN_HEADER))
        assertEquals("distil", request.getHeader(GeminiRoute.TURN_KIND_HEADER))
        assertEquals(1, server.requestCount)
        val config = Json.parseToJsonElement(request.body.readUtf8()).jsonObject.getValue("generationConfig").jsonObject
        assertEquals("application/json", config.getValue("responseMimeType").jsonPrimitive.content)
    }

    @Test
    fun aDistilRefusedAtTheDailyCapIsSkippedAndNeverRetried() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"distils_today": 20, "daily_distil_limit": 20}"""))
        assertEquals(Distilled.Skipped(GeminiCallDistiller.OVER_CAP), distiller().distill(call, emptyList(), emptyList()))
    }

    @Test
    fun aServerErrorFailsWithAFixedReasonThatCarriesNothingTheServerSaid() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error": "My car shakes above 60 on the highway"}"""))
        assertEquals(Distilled.Failed(GeminiCallDistiller.REFUSED), distiller().distill(call, emptyList(), emptyList()))
    }

    @Test
    fun anAnswerThatIsNotTheAskedJsonFails() = runBlocking {
        server.enqueue(answering("""Sure! The user said their car shakes."""))
        assertEquals(Distilled.Failed(GeminiCallDistiller.UNREADABLE), distiller().distill(call, emptyList(), emptyList()))
    }

    @Test
    fun aChangeWithNoIdOrAnUnknownActionMakesTheWholeAnswerUnreadable() = runBlocking {
        server.enqueue(answering("""{"note": "n", "changes": [{"action": "resolve"}]}"""))
        server.enqueue(answering("""{"note": "n", "changes": [{"action": "forget", "id": "1-0"}]}"""))
        repeat(2) { assertEquals(Distilled.Failed(GeminiCallDistiller.UNREADABLE), distiller().distill(call, emptyList(), emptyList())) }
    }

    @Test
    fun aModelThatDoesNotAnswerInTimeFails() = runBlocking {
        server.enqueue(answering("{}").setHeadersDelay(2, TimeUnit.SECONDS))
        assertEquals(Distilled.Failed(GeminiCallDistiller.TIMED_OUT), distiller(wait = 200.milliseconds).distill(call, emptyList(), emptyList()))
    }

    @Test
    fun aServerThatCannotBeReachedIsTriedAgainLaterWithNoAttemptSpent() = runBlocking {
        server.shutdown()
        assertEquals(Distilled.Retry(GeminiCallDistiller.NOT_SENT), distiller().distill(call, emptyList(), emptyList()))
    }

    @Test
    fun aStreamCutAfterTheFirstEventFailsSoTheCallCannotWaitForever() = runBlocking {
        val first = "data: ${sse("{\"note\": ")}\n\n"
        server.enqueue(MockResponse().setBody(first).setHeader("Content-Length", first.length * 2))
        val cutOnceTheFirstEventIsRead = object : GeminiStream by wire {
            override fun events(model: String, body: JsonObject) = wire.events(model, body).onEach { server.shutdown() }
        }
        assertEquals(Distilled.Failed(GeminiCallDistiller.CUT), distiller(stream = cutOnceTheFirstEventIsRead).distill(call, emptyList(), emptyList()))
    }

    @Test
    fun theReasonsAreFixedTextThatHoldNoWordsFromTheCall() {
        assertEquals(
            setOf(
                "the daily distil cap is reached",
                "the model did not answer in time",
                "the server or the model refused the distil",
                "the answer was not readable",
                "the distil did not reach the server",
                "the answer was cut off",
            ),
            GeminiCallDistiller.REASONS,
        )
    }

    @Test
    fun theLogNamesTheCallAndTheSizeButNoWordsFromIt() = runBlocking {
        server.enqueue(answering("""{"note": "n", "changes": []}"""))
        distiller().distill(call, emptyList(), emptyList())
        assertTrue(log.any { it.startsWith("distil sent call=${call.started.toEpochMilliseconds()}") }, log.toString())
        assertTrue(log.none { "shakes" in it }, log.toString())
    }

    private companion object {
        const val WAIT_S = 5L
    }
}
