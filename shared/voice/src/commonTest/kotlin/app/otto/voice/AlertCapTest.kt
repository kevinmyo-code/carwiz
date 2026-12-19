package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AlertCapTest {
    private val ledger = CountedAlerts()
    private val log = mutableListOf<String>()
    private var now = Instant.parse("2026-12-18T22:00:00Z")

    private fun TestScope.cap() = AlertCap(ledger, this) { now }

    private fun TestScope.say(cap: AlertCap) {
        cap.said { log += it }
        testScheduler.advanceUntilIdle()
    }

    @Test
    fun eachAlertTurnIsCountedUnderAFreshTurnIdOfItsOwn() = runTest {
        val cap = cap()

        say(cap)
        say(cap)

        assertEquals(2, ledger.turns.distinct().size)
        assertTrue(ledger.turns.all { it.length <= 100 }, "turn ids ${ledger.turns}")
        assertTrue(cap.open)
    }

    @Test
    fun theCapClosesWhenTheCountReachesTheLimitAndNotBefore() = runTest {
        val cap = cap()
        ledger.answer(AlertTally.Counted(used = 29, limit = 30))
        ledger.answer(AlertTally.Counted(used = 30, limit = 30))

        say(cap)
        assertTrue(cap.open)
        say(cap)

        assertFalse(cap.open)
        assertEquals(listOf("alert_turn_limit reached, so alerts post as notifications until midnight UTC"), log)
    }

    @Test
    fun aRefusedCountClosesTheCapUntilTheNextUtcDay() = runTest {
        val cap = cap()
        ledger.answer(AlertTally.Spent)

        say(cap)
        assertFalse(cap.open)
        now += 1.hours
        assertFalse(cap.open)
        now += 1.hours

        assertTrue(cap.open)
    }

    @Test
    fun aCountThatFailsIsLoggedAndLeavesTheCapAsItWas() = runTest {
        val cap = cap()
        ledger.failure = IllegalStateException("the backend answered 503")

        say(cap)

        assertTrue(cap.open)
        assertEquals(listOf("alert_turn count failed why=the backend answered 503"), log)
    }
}
