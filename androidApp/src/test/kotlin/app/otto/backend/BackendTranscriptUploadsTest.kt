package app.otto.backend

import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptLine.Who
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class BackendTranscriptUploadsTest {
    private val server = MockWebServer().apply { start() }
    private val store = MemoryTokenStore("install-token")
    private val token = InstallToken(store) { error("no registration in this test") }
    private val uploads = BackendTranscriptUploads(
        OkHttpClient.Builder().addInterceptor(InstallBearer(token)).build(),
        OkHttpClient(),
        token,
        server.url("/").toString(),
        appVersion = "0.4.1",
    )
    private val started = Instant.parse("2026-12-14T09:00:00.250Z")
    private val call = PastCall(
        started = started,
        car = "GTI",
        length = 95.seconds,
        lines = listOf(PastLine.Said(Who.User, "Any codes?", 1.seconds), PastLine.PhotoSent(4.seconds), PastLine.Said(Who.Otto, "One, P0420.", 2.seconds)),
        tools = listOf("read_codes"),
    )

    @AfterTest
    fun stop() = server.shutdown()

    private fun answer(code: Int) = server.enqueue(MockResponse().setResponseCode(code))

    private fun request() = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))

    @Test
    fun anUploadPostsTheTurnsAndMetadataWithTheInstallTokenAndNoCarName() = runTest {
        answer(201)
        assertEquals(ServerAnswer.Done, uploads.upload(call))
        val sent = request()
        assertEquals("POST /call_transcripts", "${sent.method} ${sent.path}")
        assertEquals("Bearer install-token", sent.getHeader("Authorization"))
        val expected = Json.parseToJsonElement(
            """
            {"call_id":"1797238800250","started_at":"2026-12-14T09:00:00.250Z","length_ms":95000,"app_version":"0.4.1",
             "platform":"android","tools":["read_codes"],"turns":[
              {"who":"user","at_ms":1000,"text":"Any codes?","photo":false},
              {"who":"user","at_ms":4000,"text":"","photo":true},
              {"who":"otto","at_ms":2000,"text":"One, P0420.","photo":false}]}
            """,
        )
        val body = Json.parseToJsonElement(sent.body.readUtf8())
        assertEquals(expected, body)
        assertTrue("car" !in body.jsonObject)
    }

    @Test
    fun aRepeatIsDoneABadBodyIsRefusedAndAnythingElseFails() = runTest {
        listOf(200 to ServerAnswer.Done, 400 to ServerAnswer.Refused("http_400"), 413 to ServerAnswer.Refused("http_413"),
            401 to ServerAnswer.Failed("http_401"), 429 to ServerAnswer.Failed("http_429"), 503 to ServerAnswer.Failed("http_503"),
        ).forEach { (code, expected) ->
            store.token = "install-token"
            answer(code)
            assertEquals(expected, uploads.upload(call), "$code")
        }
        server.shutdown()
        val unreachable = uploads.upload(call)
        assertTrue(unreachable is ServerAnswer.Failed && unreachable.why.startsWith("network"), "$unreachable")
    }

    @Test
    fun aHungUploadGivesUpAfterTheUploadTimeoutSoADeleteDoesNotWaitBehindIt() = runTest {
        val noReadLimit = OkHttpClient.Builder().readTimeout(0, TimeUnit.SECONDS).addInterceptor(InstallBearer(token)).build()
        val bounded = BackendTranscriptUploads(noReadLimit, OkHttpClient(), token, server.url("/").toString(), "0.4.1", uploadTimeout = 1.seconds)
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val clock = TimeSource.Monotonic.markNow()
        val hung = bounded.upload(call)
        assertTrue(hung is ServerAnswer.Failed && hung.why.startsWith("network"), "$hung")
        assertTrue(clock.elapsedNow() < 10.seconds, "${clock.elapsedNow()}")
    }

    @Test
    fun deletingOneCallOrAllUsesTheStoredTokenAndAGoneInstallCountsAsDeleted() = runTest {
        answer(204)
        answer(401)
        assertEquals(ServerAnswer.Done, uploads.delete(started))
        assertEquals(ServerAnswer.Done, uploads.deleteAll())
        val one = request()
        assertEquals("DELETE /call_transcripts/1797238800250", "${one.method} ${one.path}")
        assertEquals("Bearer install-token", one.getHeader("Authorization"))
        assertEquals("DELETE /call_transcripts", request().let { "${it.method} ${it.path}" })
    }

    @Test
    fun aDeleteThatFailsSaysSo() = runTest {
        answer(503)
        assertEquals(ServerAnswer.Failed("http_503"), uploads.deleteAll())
    }

    @Test
    fun withNoInstallThereIsNothingToDeleteAndNoInstallIsRegistered() = runTest {
        store.token = null
        assertEquals(ServerAnswer.Done, uploads.deleteAll())
        assertEquals(ServerAnswer.Done, uploads.delete(started))
        assertEquals(0, server.requestCount)
        assertEquals(null, store.token)
    }
}
