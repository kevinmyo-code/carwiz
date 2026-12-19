package app.otto.backend

import app.otto.voice.AlertTally
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class BackendAlertLedgerTest {
    private val http = FakeHttp()
    private val ledger = BackendAlertLedger(http, "https://otto.test/")

    @Test
    fun anAlertTurnIsPostedAsAnAlertAndItsCountIsRead() = runTest {
        http.answer(201, """{"alert_turns_today":3,"daily_alert_turn_limit":30}""")

        assertEquals(AlertTally.Counted(used = 3, limit = 30), ledger.counted("alert-1"))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Post to "https://otto.test/usage/turns", sent.method to sent.url)
        assertEquals("""{"turn_id":"alert-1","kind":"alert"}""", sent.json)
    }

    @Test
    fun aRepeatedTurnStillReadsTheCount() = runTest {
        http.answer(200, """{"alert_turns_today":30,"daily_alert_turn_limit":30}""")

        assertEquals(AlertTally.Counted(used = 30, limit = 30), ledger.counted("alert-1"))
    }

    @Test
    fun theDailyCapIsSpent() = runTest {
        http.answer(429, """{"alert_turns_today":30,"daily_alert_turn_limit":30}""")

        assertEquals(AlertTally.Spent, ledger.counted("alert-31"))
    }

    @Test
    fun anyOtherAnswerIsARefusalThatNamesTheStatus() = runTest {
        http.answer(400, """{"error":"kind must be alert or absent"}""")

        val refused = assertFailsWith<BackendRefused> { ledger.counted("alert-1") }
        assertEquals("""the backend answered 400 to an alert turn: {"error":"kind must be alert or absent"}""", refused.message)
    }

    @Test
    fun aCountWithoutTheAlertNumbersFailsLoudly() = runTest {
        http.answer(201, """{"turns_today":1,"daily_turn_limit":100}""")
        http.answer(201, "Created")

        assertEquals("the backend counted an alert turn with no alert_turns_today", assertFailsWith<BackendRefused> { ledger.counted("alert-1") }.message)
        assertFailsWith<BackendRefused> { ledger.counted("alert-2") }
    }
}
