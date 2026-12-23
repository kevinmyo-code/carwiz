package app.otto.backend

import app.otto.model.Fuel
import app.otto.voice.AnsweredTool
import app.otto.voice.BadCallWhy
import app.otto.voice.CallRating
import app.otto.voice.CallStartCar
import app.otto.voice.LoggedLine
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class BackendTranscriptUploadsTest {
    private val http = FakeHttp()
    private val store = MemoryTokenStore("install-token")
    private val token = InstallToken(store, registrations()) { error("no registration in this test") }
    private val uploads = BackendTranscriptUploads(http, token, "https://otto.test/", appVersion = "0.4.1", Platform.Iphone)
    private val started = Instant.parse("2026-12-14T09:00:00.250Z")
    private val call = PastCall(
        started = started,
        car = "GTI",
        length = 95.seconds,
        lines = listOf(PastLine.Said(Who.User, "Any codes?", 1.seconds), PastLine.PhotoSent(4.seconds), PastLine.Said(Who.Otto, "One, P0420.", 2.seconds)),
        tools = listOf("read_codes"),
        log = listOf(LoggedLine(1500.milliseconds, "end_of_turn reason=smart_turn after_last_word_ms=320")),
    )

    @Test
    fun anUploadPostsTheTurnsTheCallLogAndMetadataWithTheInstallTokenAndNoCarName() = runTest {
        http.answer(201)
        assertEquals(ServerAnswer.Done, uploads.upload(call))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post, sent.method)
        assertEquals("https://otto.test/call_transcripts", sent.url)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
        val expected = Json.parseToJsonElement(
            """
            {"call_id":"1797238800250","started_at":"2026-12-14T09:00:00.250Z","length_ms":95000,"app_version":"0.4.1",
             "platform":"ios","tools":["read_codes"],"turns":[
              {"who":"user","at_ms":1000,"text":"Any codes?","photo":false},
              {"who":"user","at_ms":4000,"text":"","photo":true},
              {"who":"otto","at_ms":2000,"text":"One, P0420.","photo":false}],
             "log":[{"at_ms":1500,"line":"end_of_turn reason=smart_turn after_last_word_ms=320"}],
             "car":null,"tool_answers":[]}
            """,
        )
        val body = checkNotNull(sent.json)
        assertEquals(expected, Json.parseToJsonElement(body))
        assertFalse("GTI" in body)
    }

    @Test
    fun aCallIsSentWithTheVersionThatTookItAlsoAfterAnUpdate() = runTest {
        http.answer(201)
        uploads.upload(call.copy(appVersion = "0.4.0"))
        assertEquals(JsonPrimitive("0.4.0"), Json.parseToJsonElement(checkNotNull(http.sent.single().json)).jsonObject["app_version"])
    }

    @Test
    fun aRatingIsPutOnItsCallWithTheReasonForABadOne() = runTest {
        val bodies = mapOf(
            CallRating.Good to """{"verdict":"good","why":null}""",
            CallRating.Bad(BadCallWhy.NotAsked) to """{"verdict":"bad","why":"not_asked"}""",
            CallRating.Bad(BadCallWhy.NotSaid) to """{"verdict":"bad","why":"not_said"}""",
            CallRating.Bad(BadCallWhy.Misheard) to """{"verdict":"bad","why":"misheard"}""",
            CallRating.Bad(BadCallWhy.WrongDiagnosis) to """{"verdict":"bad","why":"wrong_diagnosis"}""",
            CallRating.Bad(BadCallWhy.TooSlow) to """{"verdict":"bad","why":"too_slow"}""",
            CallRating.Bad(BadCallWhy.SomethingElse) to """{"verdict":"bad","why":"something_else"}""",
        )
        bodies.forEach { (rating, body) ->
            http.answer(204)
            assertEquals(ServerAnswer.Done, uploads.rate(started, rating))
            val sent = http.sent.last()
            assertEquals(HttpMethod.Put to "https://otto.test/call_transcripts/1797238800250/rating", sent.method to sent.url)
            assertEquals("Bearer install-token", sent.headers["Authorization"])
            assertEquals(Json.parseToJsonElement(body), Json.parseToJsonElement(checkNotNull(sent.json)))
        }
    }

    @Test
    fun aRatingOfACallTheServerDoesNotHoldIsDroppedAndAServerWithoutTheRouteIsTriedLater() = runTest {
        listOf(400 to ServerAnswer.Refused("http_400"), 410 to ServerAnswer.Refused("http_410"), 404 to ServerAnswer.Failed("http_404"), 500 to ServerAnswer.Failed("http_500"), 401 to ServerAnswer.Failed("http_401"))
            .forEach { (status, expected) ->
                http.answer(status)
                assertEquals(expected, uploads.rate(started, CallRating.Good), status.toString())
            }
    }

    @Test
    fun anUploadCarriesTheCarAtCallStartAndEachToolAnswer() = runTest {
        http.answer(201)
        val withCar = call.copy(
            startCar = CallStartCar(2019, "Volkswagen", "GTI", 2.0, Fuel.Gasoline, listOf("P0420")),
            toolAnswers = listOf(AnsweredTool(3.seconds, "read_freeze_frame", "P0420 frame: rpm 2100, coolant 92 C")),
        )
        uploads.upload(withCar)
        val body = Json.parseToJsonElement(checkNotNull(http.sent.single().json)).jsonObject
        val expected = Json.parseToJsonElement(
            """
            {"car":{"year":2019,"make":"Volkswagen","model":"GTI","engine_liters":2.0,"fuel":"Gasoline","codes":["P0420"]},
             "tool_answers":[{"at_ms":3000,"tool":"read_freeze_frame","answer":"P0420 frame: rpm 2100, coolant 92 C"}]}
            """,
        ).jsonObject
        assertEquals(expected, JsonObject(body.filterKeys { it in expected }))
    }

    @Test
    fun aServerThatRefusesTheCarAndToolAnswersGetsTheCallWithoutThem() = runTest {
        http.answer(400)
        http.answer(201)
        val withCar = call.copy(
            startCar = CallStartCar(2019, "Volkswagen", "GTI", 2.0, Fuel.Gasoline, listOf("P0420")),
            toolAnswers = listOf(AnsweredTool(3.seconds, "read_freeze_frame", "rpm 2100")),
        )
        assertEquals(ServerAnswer.Done, uploads.upload(withCar))
        val (first, second) = http.sent.map { Json.parseToJsonElement(checkNotNull(it.json)).jsonObject }
        assertTrue("car" in first && "tool_answers" in first)
        assertEquals(first.keys - setOf("car", "tool_answers"), second.keys)
    }

    @Test
    fun aCallRefusedWithoutTheCarToo() = runTest {
        http.answer(400)
        http.answer(400)
        assertEquals(ServerAnswer.Refused("http_400"), uploads.upload(call))
        assertEquals(2, http.sent.size)
    }

    @Test
    fun aCarWithNoScanSendsNoCodesRatherThanAnEmptyList() = runTest {
        http.answer(201)
        uploads.upload(call.copy(startCar = CallStartCar(null, "Mazda", "Miata", null, null, null)))
        val car = Json.parseToJsonElement(checkNotNull(http.sent.single().json)).jsonObject.getValue("car").jsonObject
        assertEquals(JsonNull, car.getValue("codes"))
    }

    @Test
    fun anUploadWithNoInstallRegistersOneFirst() = runTest {
        val unregistered = MemoryTokenStore()
        val registering = BackendTranscriptUploads(http, InstallToken(unregistered, registrations()) { "new-token" }, "https://otto.test", "0.4.1", Platform.Iphone)
        http.answer(201)
        assertEquals(ServerAnswer.Done, registering.upload(call))
        assertEquals("Bearer new-token", http.sent.single().headers["Authorization"])
        assertEquals("new-token", unregistered.token)
    }

    @Test
    fun aRepeatIsDoneABadBodyIsRefusedAndAnythingElseFails() = runTest {
        listOf(200 to ServerAnswer.Done, 400 to ServerAnswer.Refused("http_400"), 413 to ServerAnswer.Refused("http_413"),
            401 to ServerAnswer.Failed("http_401"), 429 to ServerAnswer.Failed("http_429"), 503 to ServerAnswer.Failed("http_503"),
        ).forEach { (code, expected) ->
            store.token = "install-token"
            http.answer(code)
            if (expected is ServerAnswer.Refused) http.answer(code)
            assertEquals(expected, uploads.upload(call), "$code")
        }
        http.unreachable = true
        val unreachable = uploads.upload(call)
        assertTrue(unreachable is ServerAnswer.Failed && unreachable.why.startsWith("network"), "$unreachable")
    }

    @Test
    fun aHungUploadGivesUpAfterTheUploadTimeoutSoADeleteDoesNotWaitBehindIt() = runTest {
        val hanging = Http { awaitCancellation() }
        val bounded = BackendTranscriptUploads(hanging, token, "https://otto.test", "0.4.1", Platform.Iphone, uploadTimeout = 20.seconds)
        val hung = bounded.upload(call)
        assertTrue(hung is ServerAnswer.Failed && hung.why.startsWith("network"), "$hung")
        assertEquals(20.seconds.inWholeMilliseconds, currentTime)
    }

    @Test
    fun deletingOneCallOrAllUsesTheStoredTokenAndAGoneInstallCountsAsDeleted() = runTest {
        http.answer(204)
        http.answer(401)
        assertEquals(ServerAnswer.Done, uploads.delete(started))
        assertEquals(ServerAnswer.Done, uploads.deleteAll())
        val (one, all) = http.sent
        assertEquals(HttpMethod.Delete to "https://otto.test/call_transcripts/1797238800250", one.method to one.url)
        assertEquals("Bearer install-token", one.headers["Authorization"])
        assertEquals(HttpMethod.Delete to "https://otto.test/call_transcripts", all.method to all.url)
        assertEquals("install-token", store.token)
    }

    @Test
    fun aDeleteThatFailsSaysSo() = runTest {
        http.answer(503)
        assertEquals(ServerAnswer.Failed("http_503"), uploads.deleteAll())
        http.unreachable = true
        val unreachable = uploads.deleteAll()
        assertTrue(unreachable is ServerAnswer.Failed && unreachable.why.startsWith("network"), "$unreachable")
    }

    @Test
    fun withNoInstallThereIsNothingToDeleteAndNoInstallIsRegistered() = runTest {
        store.token = null
        assertEquals(ServerAnswer.Done, uploads.deleteAll())
        assertEquals(ServerAnswer.Done, uploads.delete(started))
        assertEquals(emptyList(), http.sent)
        assertEquals(null, store.token)
    }
}
