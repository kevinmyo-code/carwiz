package app.otto.backend

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class BackendConsultantTest {
    private val server = MockWebServer().apply { start() }
    private val client = OkHttpClient()
    private val consultant = BackendConsultant(client, server.url("/").toString())
    private val request = ConsultRequest(ConsultWhy.OfferAfterCodes, "Why does it shake?", "Civic", listOf("P0301", "P0171"), "Car: Civic.\nFreeze frame: idle.")

    @AfterTest
    fun stop() = server.shutdown()

    private fun answer(code: Int, body: String = "") = server.enqueue(MockResponse().setResponseCode(code).setBody(body))

    @Test
    fun aConsultPostsWhyItRanAndTheCarsFactsAndReadsTheAnswer() = runTest {
        answer(201, """{"answer":"Most likely the cylinder 1 injector.","reused":false,"consults_today":1,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.Answered("Most likely the cylinder 1 injector.", reused = false), consultant.consult(request))
        val sent = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("POST /consults", "${sent.method} ${sent.path}")
        val expected = buildJsonObject {
            put("why", "offer_after_codes")
            put("question", "Why does it shake?")
            put("car", "Civic")
            put("codes", buildJsonArray { add(JsonPrimitive("P0301")); add(JsonPrimitive("P0171")) })
            put("facts", "Car: Civic.\nFreeze frame: idle.")
        }
        assertEquals(expected, Json.parseToJsonElement(sent.body.readUtf8()))
    }

    @Test
    fun aSavedAnswerIsMarkedReused() = runTest {
        answer(200, """{"answer":"A vacuum leak.","reused":true,"consults_today":1,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.Answered("A vacuum leak.", reused = true), consultant.consult(request))
    }

    @Test
    fun theDailyCapIsItsOwnReply() = runTest {
        answer(429, """{"consults_today":3,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.DailyCapReached, consultant.consult(request))
    }

    @Test
    fun aConsultStillRunningOnTheSameFindingsIsItsOwnReply() = runTest {
        answer(409, """{"in_progress":true,"consults_today":1,"daily_consult_limit":3}""")
        assertEquals(ConsultReply.StillRunning, consultant.consult(request))
    }

    @Test
    fun noAnswerFromTheModelOrABlankAnswerIsAFailureNeverAnEmptyDiagnosis() = runTest {
        answer(502, """{"error":"the consult model gave no answer"}""")
        answer(201, """{"answer":"  ","reused":false}""")
        answer(201, """{"reused":false}""")
        answer(201, "not json")
        answer(504)
        answer(401)
        val replies = List(6) { consultant.consult(request) }
        assertEquals(List(6) { true }, replies.map { it is ConsultReply.Failed }, "$replies")
    }

    @Test
    fun hangingUpDuringAConsultCancelsTheRequest() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201).setHeadersDelay(4, TimeUnit.SECONDS))
        val consulting = launch(Dispatchers.IO) { consultant.consult(request) }
        checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals(1, client.dispatcher.runningCallsCount())
        consulting.cancelAndJoin()
        withTimeout(1_000) { while (client.dispatcher.runningCallsCount() > 0) delay(20) }
    }

    @Test
    fun aLostConnectionFailsAsAnIoError() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertFailsWith<IOException> { consultant.consult(request) }
    }
}
