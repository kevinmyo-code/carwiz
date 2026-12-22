package app.otto.backend

import app.otto.sync.AccountKey
import app.otto.sync.SealedRecord
import app.otto.sync.StoreName
import app.otto.sync.SyncAnswer
import app.otto.sync.SyncPage
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackendSyncServerTest {
    private val http = FakeHttp()
    private val token = InstallToken(MemoryTokenStore("install-token"), registrations()) { error("no registration in this test") }
    private val server = BackendSyncServer(http, token, "https://otto.test/")

    private val keyId = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35"
    private val user = "0b9d8c7e-1111-4222-8333-944455566677"
    private val id = "NQ5GxY8gWTl298ODNYVzug"
    private val other = "KeHAXbmU6iBXBXRKnzuoYw"

    private suspend fun pull() = server.pull(StoreName.Garage, keyId, 7)

    private suspend fun push() = server.push(StoreName.Garage, keyId, 7, listOf(SealedRecord(id, null)))

    @Test
    fun theKeyIsPostedForWithTheInstallTokenAndRead() = runTest {
        val bytes = ByteArray(32) { it.toByte() }
        http.answer(200, """{"user_id":"$user","key_id":"$keyId","key":"${Base64.encode(bytes)}"}""")

        val key = assertIs<SyncAnswer.Done<AccountKey>>(server.key()).value

        assertEquals(user to keyId, key.account to key.id)
        assertContentEquals(bytes, key.bytes)
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/sync/key", sent.method to sent.url)
        assertNull(sent.json)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
    }

    @Test
    fun aPullAsksForWhatChangedAfterTheHeadAndReadsLiveAndDeletedRecords() = runTest {
        http.answer(200, """{"head":9,"more":true,"records":[{"id":"$id","sealed":"AQID/w=="},{"id":"$other","sealed":null}]}""")

        val page = assertIs<SyncAnswer.Done<SyncPage>>(server.pull(StoreName.Memory, keyId, 7)).value

        val sent = http.sent.single()
        assertEquals(HttpMethod.Get to "https://otto.test/sync/memory", sent.method to sent.url)
        assertEquals(listOf("key_id" to keyId, "after" to "7"), sent.query)
        assertNull(sent.json)
        assertEquals(9L to true, page.head to page.more)
        assertEquals(listOf(id, other), page.records.map { it.id })
        assertContentEquals(byteArrayOf(1, 2, 3, -1), page.records[0].sealed)
        assertNull(page.records[1].sealed)
    }

    @Test
    fun aPushSendsExactlyTheKeyTheHeadAndTheRecordsInOrder() = runTest {
        http.answer(200, """{"head":9}""")

        val records = listOf(SealedRecord(id, byteArrayOf(1, 2, 3, -1)), SealedRecord(other, null))
        assertEquals(SyncAnswer.Done(9L), server.push(StoreName.Garage, keyId, 7, records))

        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/sync/garage", sent.method to sent.url)
        assertTrue(sent.query.isEmpty())
        assertEquals("""{"key_id":"$keyId","after":7,"records":[{"id":"$id","sealed":"AQID/w=="},{"id":"$other","sealed":null}]}""", sent.json)
    }

    @Test
    fun eachRefusalMapsToItsAnswerForEveryRequest() = runTest {
        val refusals = listOf(
            Triple(401, "", SyncAnswer.SignedOut),
            Triple(401, """{"error":"unknown install"}""", SyncAnswer.SignedOut),
            Triple(403, """{"error":"not_signed_in"}""", SyncAnswer.SignedOut),
            Triple(409, """{"error":"behind","head":12}""", SyncAnswer.Behind),
            Triple(409, """{"error":"start_over"}""", SyncAnswer.StartOver),
            Triple(413, """{"error":"full"}""", SyncAnswer.Full),
            Triple(503, """{"error":"sync_not_configured"}""", SyncAnswer.NotSetUp),
        )
        for ((status, body, expected) in refusals) {
            val registered = BackendSyncServer(http, InstallToken(MemoryTokenStore(), registrations()) { "install-token" }, "https://otto.test")
            val requests = listOf<suspend () -> SyncAnswer<*>>(
                { registered.key() },
                { registered.pull(StoreName.Garage, keyId, 7) },
                { registered.push(StoreName.Garage, keyId, 7, listOf(SealedRecord(id, null))) },
            )
            for (request in requests) {
                http.answer(status, body)
                assertEquals<SyncAnswer<*>>(expected, request(), "$status $body")
            }
        }
    }

    @Test
    fun anyOtherStatusIsAFailureThatNamesTheStatusAndNotTheBody() = runTest {
        val refusals = listOf(
            400 to """{"error":"secret detail"}""",
            403 to """{"error":"blocked"}""",
            403 to "",
            409 to """{"error":"something"}""",
            413 to "<html>secret detail</html>",
            413 to """["full"]""",
            429 to """{"error":"too_many_sync_requests"}""",
            500 to "",
            502 to """{"error":{"full":1}}""",
            503 to "secret detail",
            201 to """{"head":9}""",
        )
        for ((status, body) in refusals) {
            http.answer(status, body)
            assertEquals(SyncAnswer.Failed("http_$status"), push(), "$status $body")
        }
    }

    @Test
    fun anAnswerThatCannotBeReadIsAFailureThatHidesTheBody() = runTest {
        val good = Base64.encode(ByteArray(32))
        val keys = listOf(
            "", "[]", "not json secret",
            """{"user_id":"u","key_id":"k"}""",
            """{"user_id":"u","key_id":"k","key":"${Base64.encode(ByteArray(31))}"}""",
            """{"user_id":"u","key_id":"k","key":"*secret*"}""",
            """{"user_id":null,"key_id":"k","key":"$good"}""",
        )
        val pages = listOf(
            """{"more":false,"records":[]}""",
            """{"head":1,"records":[]}""",
            """{"head":1,"more":"maybe","records":[]}""",
            """{"head":1,"more":false}""",
            """{"head":1,"more":false,"records":[1]}""",
            """{"head":1,"more":false,"records":[{"id":"$id"}]}""",
            """{"head":1,"more":false,"records":[{"id":"$id","sealed":"%%"}]}""",
            """{"head":1,"more":false,"records":[{"id":"$id","sealed":7}]}""",
        )
        val heads = listOf("{}", """{"head":null}""", """{"head":"x"}""", """{"head":[1]}""")
        suspend fun check(bodies: List<String>, request: suspend () -> SyncAnswer<*>) = bodies.forEach {
            http.answer(200, it)
            assertEquals<SyncAnswer<*>>(SyncAnswer.Failed("the answer could not be read"), request(), it)
        }
        check(keys, server::key)
        check(pages, ::pull)
        check(heads, ::push)
    }

    @Test
    fun aDroppedConnectionIsAFailure() = runTest {
        http.unreachable = true

        assertIs<SyncAnswer.Failed>(server.key())
        assertIs<SyncAnswer.Failed>(pull())
        assertIs<SyncAnswer.Failed>(push())
    }

    @Test
    fun aTokenThatCannotBeReadIsAFailure() = runTest {
        val locked = MemoryTokenStore().apply { readFails = IllegalStateException("locked") }

        assertIs<SyncAnswer.Failed>(BackendSyncServer(http, InstallToken(locked, registrations()) { "t" }, "https://otto.test").key())
        assertTrue(http.sent.isEmpty())
    }

    @Test
    fun aRequestThatGetsNoAnswerFailsAfterSixtySecondsAndTheConnectionWaitsAsLong() = runTest {
        val requests = mutableListOf<HttpRequest>()
        val silent = BackendSyncServer({ requests += it; awaitCancellation() }, token, "https://otto.test")

        assertIs<SyncAnswer.Failed>(silent.pull(StoreName.Garage, keyId, 0))
        assertEquals(60_000, currentTime)
        assertEquals(60.seconds, requests.single().readTimeout)
    }

    @Test
    fun aCancelledRequestIsCancelledAndNotAFailure() = runTest {
        val asked = CompletableDeferred<Unit>()
        var answered = false
        val silent = BackendSyncServer({ asked.complete(Unit); awaitCancellation() }, token, "https://otto.test")
        val request = launch {
            silent.key()
            answered = true
        }
        asked.await()
        request.cancelAndJoin()
        runCurrent()

        assertFalse(answered)
    }
}
