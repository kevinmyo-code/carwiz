package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.runTest

class BackendTalkLedgerTest {
    private val http = FakeHttp()
    private val log = mutableListOf<String>()

    @Test
    fun aCallsTalkIsPostedInWholeSecondsUnderItsCallId() = runTest {
        http.answer(200)

        BackendTalkLedger(http, "https://otto.test/", this) { log += it }.talked("call-1", 95_900.milliseconds)
        testScheduler.advanceUntilIdle()

        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/voice_talk", sent.method to sent.url)
        assertEquals("""{"call_id":"call-1","seconds":95}""", sent.json)
        assertEquals(emptyList<String>(), log)
    }

    @Test
    fun aReportThatFailsIsLoggedAndDoesNotThrowIntoTheCall() = runTest {
        http.answer(500)
        val ledger = BackendTalkLedger(http, "https://otto.test", this) { log += it }

        ledger.talked("call-1", 30_000.milliseconds)
        testScheduler.advanceUntilIdle()
        http.unreachable = true
        ledger.talked("call-1", 60_000.milliseconds)
        testScheduler.advanceUntilIdle()

        assertEquals(listOf("voice_talk report refused seconds=30 status=500", "voice_talk report failed seconds=60 why=the connection dropped"), log)
    }
}
