package app.otto.backend

import app.otto.voice.LoggedLine
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class BackendTranscriptUploadsTest {
    private val http = FakeHttp()
    private val store = MemoryTokenStore("install-token")
    private val token = InstallToken(store) { error("no registration in this test") }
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
             "log":[{"at_ms":1500,"line":"end_of_turn reason=smart_turn after_last_word_ms=320"}]}
            """,
        )
        val body = Json.parseToJsonElement(checkNotNull(sent.json))
        assertEquals(expected, body)
        assertTrue("car" !in body.jsonObject)
    }

    @Test
    fun anUploadWithNoInstallRegistersOneFirst() = runTest {
        val unregistered = MemoryTokenStore()
        val registering = BackendTranscriptUploads(http, InstallToken(unregistered) { "new-token" }, "https://otto.test", "0.4.1", Platform.Iphone)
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
