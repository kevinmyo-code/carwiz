package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSyncHoldTest : SyncBench() {
    private fun requestsTake(wait: Duration) {
        server.beforeAnswer = { null.also { delay(wait) } }
    }

    private fun TestScope.holdsUntil(end: CompletableDeferred<Unit>) = launch { sync.held { end.await() } }

    @Test
    fun holdingStopsASlowRequestAtOnceAndARoundStartsRightAfter() = runTest {
        garage.edit(car, text("Civic"))
        requestsTake(3.minutes)
        starts()
        passes(1.minutes)

        val startedAt = sync.held { currentTime.also { garage.erase() } }

        assertEquals(1.minutes.inWholeMilliseconds, startedAt)
        requestsTake(Duration.ZERO)
        runCurrent()
        assertEquals(SyncState.InStep, sync.state.value)
        assertEquals(0, live())
    }

    @Test
    fun aRoundStoppedBetweenTwoRequestsSendsNoMore() = runTest {
        garage.edit(car, text("Civic"))
        server.beforeAnswer = { request -> null.also { if (request == "pull") delay(1.minutes) } }
        starts()
        assertEquals(2, server.requests)

        sync.held { delay(1.hours) }

        assertEquals(2, server.requests)
        assertEquals(0, live())
    }

    @Test
    fun noRoundStartsUntilTheLastOfTwoHoldsEnds() = runTest {
        starts()
        val first = CompletableDeferred<Unit>()
        val second = CompletableDeferred<Unit>()
        holdsUntil(first)
        holdsUntil(second)
        runCurrent()
        garage.edit(car, text("Civic"))
        assertEquals(0, requestsAfter(1.hours))

        first.complete(Unit)
        assertEquals(0, requestsAfter(1.hours))
        second.complete(Unit)
        runCurrent()

        assertEquals(1, live())
        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun workThatFailsEndsItsHold() = runTest {
        starts()

        assertTrue(runCatching { sync.held { error("the work broke") } }.isFailure)

        assertEquals(2, requestsAfter(Duration.ZERO))
    }

    @Test
    fun lookingForWhatWaitsAndSayingYesLetTheRoundInProgressEnd() = runTest {
        var cancelled = false
        server.beforeAnswer = {
            cancelled = true
            delay(1.minutes)
            cancelled = false
            null
        }
        garage.edit(car, text("Civic"))
        starts()
        garage.edit(car, text("Accord"))
        launch { sync.addToThisAccount() }
        passes(10.minutes)

        assertFalse(cancelled)
        assertEquals(1, server.keysAsked)
        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun aHoldDuringACallWaitsForTheCallToSyncAgain() = runTest {
        callUp.value = true
        starts()

        sync.held { garage.edit(car, text("Civic")) }
        assertEquals(0, requestsAfter(1.seconds))

        callUp.value = false
        runCurrent()
        assertEquals(1, live())
    }
}
