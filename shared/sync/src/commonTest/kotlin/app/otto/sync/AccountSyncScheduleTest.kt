package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSyncScheduleTest : SyncBench() {
    @Test
    fun signingInSyncsTheGarageThenTheMemory() = runTest {
        garage.edit(car, text("Civic"))
        memory.edit(fact, text("likes jazz"))

        starts()

        assertEquals(SyncState.InStep, sync.state.value)
        assertEquals(listOf(StoreName.Garage, StoreName.Memory), server.pulls.map { it.first })
        assertEquals(listOf(StoreName.Garage, StoreName.Memory), server.pushes.map { it.store })
        assertEquals(1, server.keysAsked)
    }

    @Test
    fun nothingRunsWhileNoOneIsSignedInAndSigningOutForgetsTheKey() = runTest {
        signedIn.value = false
        starts()
        assertEquals(0, requestsAfter(1.hours))
        assertEquals(SyncState.Off, sync.state.value)

        signedIn.value = true
        runCurrent()
        assertEquals(SyncState.InStep, sync.state.value)
        signedIn.value = false
        runCurrent()
        assertEquals(SyncState.Off, sync.state.value)
        garage.edit(car, text("Civic"))
        assertEquals(0, requestsAfter(1.hours))

        signedIn.value = true
        runCurrent()
        assertEquals(2, server.keysAsked)
        assertEquals(1, live())
    }

    @Test
    fun aGarageThatIsNotInStepKeepsTheMemoryBack() = runTest {
        garage.canRead = false
        memory.edit(fact, text("likes jazz"))

        starts()

        assertEquals(SyncState.Waiting, sync.state.value)
        assertTrue(server.pulls.isEmpty())
    }

    @Test
    fun aCallStopsTheRoundInProgressAndNothingRunsUntilItEnds() = runTest {
        val asked = CompletableDeferred<Unit>()
        var cancelled = false
        server.beforeAnswer = {
            asked.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                cancelled = true
            }
        }
        starts()
        assertTrue(asked.isCompleted)
        assertEquals(SyncState.Working, sync.state.value)

        callUp.value = true
        runCurrent()
        assertTrue(cancelled)
        assertEquals(1, server.requests)
        server.beforeAnswer = { null }
        garage.edit(car, text("Civic"))
        shown.value = false
        shown.value = true
        assertEquals(0, requestsAfter(1.hours))
        assertEquals(SyncState.Working, sync.state.value)

        callUp.value = false
        runCurrent()
        assertEquals(SyncState.InStep, sync.state.value)
        assertEquals(1, live())
    }

    @Test
    fun aRoundRunsWhenACallEndsAndNotWhenItStarts() = runTest {
        starts()

        callUp.value = true
        assertEquals(0, requestsAfter(1.hours))
        callUp.value = false
        assertEquals(2, requestsAfter(Duration.ZERO))
    }

    @Test
    fun aRoundRunsEveryFiveMinutesOnlyWhileTheAppIsOnTheScreen() = runTest {
        starts()
        assertEquals(5.minutes, waitsForTheNextRound())
        assertEquals(5.minutes, waitsForTheNextRound())

        shown.value = false
        assertEquals(0, requestsAfter(2.hours))
        shown.value = true
        runCurrent()
        assertEquals(5.minutes, waitsForTheNextRound())
    }

    @Test
    fun comingToTheScreenRunsARoundAtOnce() = runTest {
        shown.value = false
        starts()

        shown.value = true

        assertEquals(2, requestsAfter(Duration.ZERO))
    }

    @Test
    fun anEditGoesOutTenSecondsAfterTheFirstOneEvenWhenMoreFollow() = runTest {
        shown.value = false
        starts()
        passes(1.minutes)
        garage.edit(car, text("0"))
        repeat(9) {
            passes(1.seconds)
            garage.edit(car, text("$it"))
        }
        assertEquals(0, live())

        passes(1.seconds)

        assertEquals(1, live())
        assertEquals(emptyList(), log.filter { "failed" in it })
    }

    @Test
    fun theEnginesOwnSavesStartNoRound() = runTest {
        shown.value = false
        garage.edit(car, text("Civic"))
        starts()
        assertTrue(garage.saves > 0)

        assertEquals(0, requestsAfter(1.hours))
    }

    @Test
    fun anEditMadeDuringARoundGoesOutTenSecondsAfterIt() = runTest {
        shown.value = false
        garage.edit(car, text("first"))
        server.beforeAnswer = { request -> null.also { if (request == "push" && server.pushes.size == 1) garage.edit(car, text("second")) } }
        starts()
        assertEquals(1, server.pushes.size)

        passes(10.seconds)

        assertEquals(2, server.pushes.size)
    }

    @Test
    fun aFailureIsRetriedAfterAWaitThatDoublesUpToThirtyMinutes() = runTest {
        shown.value = false
        garage.edit(car, text("Civic"))
        server.refusal = offline
        starts()
        assertEquals(SyncState.Waiting, sync.state.value)

        val waits = List(9) { waitsForTheNextRound() }

        assertEquals(listOf(15.seconds, 30.seconds, 1.minutes, 2.minutes, 4.minutes, 8.minutes, 16.minutes, 30.minutes, 30.minutes), waits)
    }

    @Test
    fun aFailureAfterTheAccountIsKnownWaitsJustAsLong() = runTest {
        shown.value = false
        garage.edit(car, text("Civic"))
        server.refusesPushes = offline
        starts()

        assertEquals(listOf(15.seconds, 30.seconds, 1.minutes), List(3) { waitsForTheNextRound() })
    }

    @Test
    fun aSuccessResetsTheWait() = runTest {
        shown.value = false
        garage.edit(car, text("Civic"))
        server.refusal = offline
        starts()
        passes(5.minutes)
        server.refusal = null
        passes(10.minutes)
        assertEquals(SyncState.InStep, sync.state.value)

        server.refusal = offline
        garage.edit(car, text("Accord"))
        assertEquals(10.seconds, waitsForTheNextRound())
        assertEquals(15.seconds, waitsForTheNextRound())
    }

    @Test
    fun comingToTheScreenDoesNotWaitForTheRetry() = runTest {
        shown.value = false
        garage.edit(car, text("Civic"))
        server.refusal = offline
        starts()
        passes(20.minutes)
        server.refusal = null

        shown.value = true
        runCurrent()

        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun awayFromTheScreenAFailureIsRetriedOnlyWhenSomethingWaitsToGoOut() = runTest {
        starts()
        server.refusal = offline
        passes(5.minutes)
        assertEquals(SyncState.Waiting, sync.state.value)
        shown.value = false
        assertEquals(0, requestsAfter(2.hours))

        garage.edit(car, text("Civic"))
        assertEquals(10.seconds, waitsForTheNextRound())
        assertEquals(30.seconds, waitsForTheNextRound())
    }

    @Test
    fun onTheScreenAFailureIsRetriedWithNothingWaitingAndAtLeastEveryFiveMinutes() = runTest {
        starts()
        passes(1.seconds)
        server.refusal = offline
        waitsForTheNextRound()

        assertEquals(
            listOf(15.seconds, 30.seconds, 1.minutes, 2.minutes, 4.minutes, 5.minutes, 5.minutes),
            List(7) { waitsForTheNextRound() },
        )
    }
}
