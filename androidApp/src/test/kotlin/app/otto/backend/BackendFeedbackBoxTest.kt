package app.otto.backend

import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class BackendFeedbackBoxTest {
    private val server = MockWebServer().apply { start() }
    private val box = BackendFeedbackBox(OkHttpClient(), server.url("/").toString(), appVersion = "0.4.1")
    private val said = "I have a suggestion: the app should show my fuel economy."

    @AfterTest
    fun stop() = server.shutdown()

    private fun answer(code: Int) = server.enqueue(MockResponse().setResponseCode(code))

    private fun sentBody() = Json.parseToJsonElement(checkNotNull(server.takeRequest(5, TimeUnit.SECONDS)).body.readUtf8()).jsonObject

    private fun strings(values: List<String>) = buildJsonArray { values.forEach { add(JsonPrimitive(it)) } }

    @Test
    fun aSuggestionPostsItsSummaryWordsVersionAndPlatformAndNoTurnMarks() = runTest {
        answer(201)
        assertEquals(FeedbackSent.Sent, box.send(Feedback.Suggestion("Show fuel economy in the app.", said)))
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("POST /feedback", "${sent.method} ${sent.path}")
        val expected = buildJsonObject {
            put("type", "suggestion")
            put("summary", "Show fuel economy in the app.")
            put("user_said", said)
            put("app_version", "0.4.1")
            put("platform", "android")
        }
        assertEquals(expected, Json.parseToJsonElement(sent.body.readUtf8()))
    }

    @Test
    fun aProblemPostsTheTurnMarks() = runTest {
        answer(201)
        val marks = listOf(listOf("turn_start state=listening via=vad", "stt_final ms=180 chars=40"), listOf("typed_turn"))
        box.send(Feedback.Problem("The app keeps disconnecting.", said, marks))
        val body = sentBody()
        assertEquals(JsonPrimitive("problem"), body["type"])
        assertEquals(JsonArray(marks.map(::strings)), body["turn_marks"])
    }

    @Test
    fun aSuggestionSendsNoTurnMarksField() = runTest {
        answer(201)
        box.send(Feedback.Suggestion("Show fuel economy.", said))
        assertFalse("turn_marks" in sentBody())
    }

    @Test
    fun anyAnswerButCreatedIsAFailureNamingTheStatus() = runTest {
        listOf(400, 401, 413, 500, 200).forEach { code ->
            answer(code)
            assertEquals(FeedbackSent.Failed("the backend answered $code"), box.send(Feedback.Suggestion("Show fuel economy.", said)))
        }
    }

    @Test
    fun aDroppedConnectionIsAFailureNotAnException() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val sent = box.send(Feedback.Suggestion("Show fuel economy.", said))
        assertEquals(true, sent is FeedbackSent.Failed)
    }
}
