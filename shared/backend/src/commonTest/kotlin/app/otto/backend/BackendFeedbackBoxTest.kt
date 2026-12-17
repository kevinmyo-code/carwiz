package app.otto.backend

import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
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

class BackendFeedbackBoxTest {
    private val http = FakeHttp()
    private val box = BackendFeedbackBox(http, "https://otto.test/", appVersion = "0.4.1", Platform.Android)
    private val said = "I have a suggestion: the app should show my fuel economy."

    private fun sentBody() = Json.parseToJsonElement(checkNotNull(http.sent.last().json)).jsonObject

    private fun strings(values: List<String>) = buildJsonArray { values.forEach { add(JsonPrimitive(it)) } }

    @Test
    fun aSuggestionPostsItsSummaryWordsVersionAndPlatformAndNoTurnMarks() = runTest {
        http.answer(201)
        assertEquals(FeedbackSent.Sent, box.send(Feedback.Suggestion("Show fuel economy in the app.", said)))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/feedback", sent.method to sent.url)
        val expected = buildJsonObject {
            put("type", "suggestion")
            put("summary", "Show fuel economy in the app.")
            put("user_said", said)
            put("app_version", "0.4.1")
            put("platform", "android")
        }
        assertEquals(expected, sentBody())
    }

    @Test
    fun theIphoneNamesItsOwnPlatform() = runTest {
        http.answer(201)
        BackendFeedbackBox(http, "https://otto.test/", appVersion = "0.4.1", Platform.Iphone).send(Feedback.Suggestion("Show fuel economy.", said))
        assertEquals(JsonPrimitive("ios"), sentBody()["platform"])
    }

    @Test
    fun aProblemPostsTheTurnMarks() = runTest {
        http.answer(201)
        val marks = listOf(listOf("turn_start state=listening via=vad", "stt_final ms=180 chars=40"), listOf("typed_turn"))
        box.send(Feedback.Problem("The app keeps disconnecting.", said, marks))
        val body = sentBody()
        assertEquals(JsonPrimitive("problem"), body["type"])
        assertEquals(JsonArray(marks.map(::strings)), body["turn_marks"])
    }

    @Test
    fun aSuggestionSendsNoTurnMarksField() = runTest {
        http.answer(201)
        box.send(Feedback.Suggestion("Show fuel economy.", said))
        assertFalse("turn_marks" in sentBody())
    }

    @Test
    fun anyAnswerButCreatedIsAFailureNamingOnlyTheStatus() = runTest {
        listOf(400, 401, 413, 429, 500, 200).forEach { code ->
            http.answer(code)
            assertEquals(FeedbackSent.Failed("http_$code"), box.send(Feedback.Suggestion("Show fuel economy.", said)))
        }
    }

    @Test
    fun aFeedbackPostAsksOnlyForTheStatus() = runTest {
        http.answer(201)
        box.send(Feedback.Suggestion("Show fuel economy.", said))
        assertEquals(AnswerUse.StatusOnly, http.sent.single().answer)
    }

    @Test
    fun aDroppedConnectionIsAFailureNotAnException() = runTest {
        http.unreachable = true
        assertEquals(FeedbackSent.Failed("network"), box.send(Feedback.Suggestion("Show fuel economy.", said)))
    }
}
