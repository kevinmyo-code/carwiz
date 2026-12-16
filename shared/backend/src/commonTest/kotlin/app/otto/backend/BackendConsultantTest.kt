package app.otto.backend

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendConsultantTest {
    private val http = FakeHttp()
    private val consultant = BackendConsultant(http, "https://otto.test/")
    private val request = ConsultRequest(ConsultWhy.OfferAfterCodes, "Why does it shake?", "Civic", listOf("P0301", "P0171"), "Car: Civic.\nFreeze frame: idle.")

    @Test
    fun aConsultPostsWhyItRanAndTheCarsFactsAndReadsTheAnswer() = runTest {
        http.answer(201, """{"answer":"Most likely the cylinder 1 injector.","reused":false,"consults_today":1,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.Answered("Most likely the cylinder 1 injector.", reused = false), consultant.consult(request))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/consults", sent.method to sent.url)
        val expected = buildJsonObject {
            put("why", "offer_after_codes")
            put("question", "Why does it shake?")
            put("car", "Civic")
            put("codes", buildJsonArray { add(JsonPrimitive("P0301")); add(JsonPrimitive("P0171")) })
            put("facts", "Car: Civic.\nFreeze frame: idle.")
        }
        assertEquals(expected, Json.parseToJsonElement(checkNotNull(sent.json)))
    }

    @Test
    fun aConsultWaitsFortySecondsForTheAnswer() = runTest {
        http.answer(201, """{"answer":"A vacuum leak."}""")
        consultant.consult(request)
        assertEquals(40.seconds, http.sent.single().readTimeout)
    }

    @Test
    fun aSavedAnswerIsMarkedReused() = runTest {
        http.answer(200, """{"answer":"A vacuum leak.","reused":true,"consults_today":1,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.Answered("A vacuum leak.", reused = true), consultant.consult(request))
    }

    @Test
    fun theDailyCapIsItsOwnReply() = runTest {
        http.answer(429, """{"consults_today":3,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.DailyCapReached, consultant.consult(request))
    }

    @Test
    fun aConsultStillRunningOnTheSameFindingsIsItsOwnReply() = runTest {
        http.answer(409, """{"in_progress":true,"consults_today":1,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.StillRunning, consultant.consult(request))
    }

    @Test
    fun noAnswerFromTheModelOrABlankAnswerIsAFailureNeverAnEmptyDiagnosis() = runTest {
        http.answer(502, """{"error":"the consult model gave no answer"}""")
        http.answer(201, """{"answer":"  ","reused":false}""")
        http.answer(201, """{"reused":false}""")
        http.answer(201, "not json")
        http.answer(504)
        http.answer(401)
        val replies = List(6) { consultant.consult(request) }
        assertEquals(List(6) { true }, replies.map { it is ConsultReply.Failed }, "$replies")
    }

    @Test
    fun aLostConnectionFailsAsATransportError() = runTest {
        http.unreachable = true
        assertFailsWith<TransportException> { consultant.consult(request) }
    }

    @Test
    fun anAnswerWhoseBodyCannotBeReadFailsAsATransportError() = runTest {
        http.answerWithUnreadBody(201)
        assertFailsWith<TransportException> { consultant.consult(request) }
    }
}
