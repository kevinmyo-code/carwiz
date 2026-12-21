package app.otto.backend

import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogLine
import app.otto.garage.LogSent
import app.otto.obd.LogTopic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class BackendLogUploadsTest {
    private val http = FakeHttp()
    private val store = MemoryTokenStore("install-token")
    private val token = InstallToken(store, registrations()) { error("no registration in this test") }
    private val uploads = BackendLogUploads(http, token, "https://otto.test/", appVersion = "0.6.0", Platform.Android)
    private val batch = LogBatch(
        "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35",
        listOf(
            LogLine(Instant.parse("2026-12-21T09:30:00.120Z"), LogTopic.Ble, "connected to OBDII"),
            LogLine(Instant.parse("2026-12-21T09:30:01Z"), LogTopic.Elm, "> ATZ"),
            LogLine(Instant.parse("2026-12-21T09:30:02Z"), LogTopic.Garage, "adapter lost"),
        ),
        dropped = 4,
    )

    @Test
    fun aBatchPostsItsLinesWithLowercaseTopicsAndTheInstallToken() = runTest {
        http.answer(201)

        assertEquals(LogSent.Stored, uploads.upload(batch))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/diagnostic_logs", sent.method to sent.url)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
        val expected = Json.parseToJsonElement(
            """
            {"batch_id":"7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35","app_version":"0.6.0","platform":"android","dropped":4,
             "lines":[{"at":"2026-12-21T09:30:00.120Z","topic":"ble","line":"connected to OBDII"},
                      {"at":"2026-12-21T09:30:01Z","topic":"elm","line":"> ATZ"},
                      {"at":"2026-12-21T09:30:02Z","topic":"garage","line":"adapter lost"}]}
            """,
        )
        assertEquals(expected, Json.parseToJsonElement(checkNotNull(sent.json)))
    }

    @Test
    fun aRepeatIsStoredABadBodyOrAFullDayIsRefusedAndAnythingElseFails() = runTest {
        listOf(
            200 to LogSent.Stored,
            400 to LogSent.Refused("http_400"),
            429 to LogSent.Refused("http_429"),
            503 to LogSent.Failed("http_503"),
            401 to LogSent.Failed("http_401"),
        ).forEach { (status, expected) ->
            http.answer(status)
            assertEquals(expected, uploads.upload(batch), status.toString())
        }
    }

    @Test
    fun aDroppedConnectionOrNoAnswerFails() = runTest {
        http.unreachable = true
        assertIs<LogSent.Failed>(uploads.upload(batch))

        val silent = BackendLogUploads({ awaitCancellation() }, token, "https://otto.test", "0.6.0", Platform.Iphone, uploadTimeout = 5.seconds)
        assertEquals(LogSent.Failed("no answer in 5s"), silent.upload(batch))
    }

    @Test
    fun deletingUsesTheStoredTokenAndAGoneInstallCountsAsDeleted() = runTest {
        http.answer(204)
        http.answer(401)

        assertEquals(LogDelete.Done, uploads.deleteAll())
        assertEquals(LogDelete.Done, uploads.deleteAll())
        val sent = http.sent.first()
        assertEquals(HttpMethod.Delete to "https://otto.test/diagnostic_logs", sent.method to sent.url)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
        assertEquals("install-token", store.token)
    }

    @Test
    fun aDeleteThatFailsSaysSo() = runTest {
        http.answer(503)
        assertEquals(LogDelete.Failed("http_503"), uploads.deleteAll())
        http.unreachable = true
        assertIs<LogDelete.Failed>(uploads.deleteAll())
    }

    @Test
    fun withNoInstallThereIsNothingToDelete() = runTest {
        store.token = null
        assertEquals(LogDelete.Done, uploads.deleteAll())
        assertEquals(emptyList(), http.sent)
    }
}
