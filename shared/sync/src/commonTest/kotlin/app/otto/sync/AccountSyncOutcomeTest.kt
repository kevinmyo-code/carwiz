package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSyncOutcomeTest : SyncBench() {
    @Test
    fun workingShowsOnlyUntilTheFirstRoundHasEnded() = runTest {
        val states = mutableListOf<SyncState>()
        backgroundScope.launch { sync.state.collect { states += it } }
        runCurrent()
        starts()
        passes(20.minutes)

        assertEquals(listOf(SyncState.Off, SyncState.Working, SyncState.InStep), states)
    }

    @Test
    fun eachSignedOutAnswerIsToldAndThenWaitsLikeAFailure() = runTest {
        garage.edit(car, text("Civic"))
        server.refusal = SyncAnswer.SignedOut
        starts()
        assertEquals(1 to SyncState.Waiting, timesSignedOut to sync.state.value)

        assertEquals(listOf(15.seconds, 30.seconds), List(2) { waitsForTheNextRound() })

        assertEquals(3, timesSignedOut)
    }

    @Test
    fun tellingTheSignOutRunsToItsEndAlthoughItStopsTheSync() = runTest {
        var finished = false
        signedOut = {
            signedIn.value = false
            sync.held { delay(1.seconds) }
            finished = true
        }
        server.refusal = SyncAnswer.SignedOut

        starts()
        passes(1.seconds)

        assertTrue(finished)
        assertEquals(SyncState.Off, sync.state.value)
    }

    @Test
    fun notSetUpAndFullShowAndEndWhenTheyAreOver() = runTest {
        garage.edit(car, text("Civic"))
        server.refusal = SyncAnswer.NotSetUp
        starts()
        assertEquals(SyncState.NotSetUp, sync.state.value)

        server.refusal = null
        server.refusesPushes = SyncAnswer.Full
        assertEquals(5.minutes, waitsForTheNextRound())
        assertEquals(SyncState.Full, sync.state.value)

        server.refusesPushes = null
        garage.edit(car, text("Accord"))
        assertEquals(10.seconds, waitsForTheNextRound())
        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun aFullGarageDoesNotKeepTheMemoryBackAndStillShows() = runTest {
        memory.edit(fact, text("likes jazz"))
        starts()
        assertEquals(1, live())
        garage.edit(car, text("Civic"))
        memory.delete(fact)
        server.mostLive = 0

        passes(10.seconds)

        assertEquals(SyncState.Full, sync.state.value)
        assertEquals(0, live())
    }

    @Test
    fun aWrongKeySendsNothingAndTheNextRoundAsksForTheRightOne() = runTest {
        garage.edit(car, text("Civic"))
        starts()
        signedIn.value = false
        runCurrent()
        server.wrongKey = ByteArray(32) { 7 }
        val before = server.pulls.size to server.pushes.size
        signedIn.value = true
        runCurrent()
        assertEquals(SyncState.Waiting, sync.state.value)
        assertEquals(before, server.pulls.size to server.pushes.size)

        server.wrongKey = null
        passes(15.seconds)

        assertEquals(SyncState.InStep, sync.state.value)
        assertEquals(1, live())
        assertEquals(setOf(car), garage.parts.keys)
    }

    private suspend fun syncedByAnotherUser() {
        garage.edit(car, text("Civic"))
        memory.edit(fact, text("likes jazz"))
        val before = FakeSyncServer().apply { account = "user-0" }
        AccountRound(listOf(garage, memory), before, FakeCipher(), "build-1") {}.run()
    }

    @Test
    fun anotherAccountAsksBeforeAnythingIsSentAndTheYesAddsEverything() = runTest {
        syncedByAnotherUser()
        starts()
        assertEquals(SyncState.AnotherAccount, sync.state.value)
        garage.edit(car, text("Accord"))
        passes(1.hours)
        assertTrue(server.pulls.isEmpty() && server.pushes.isEmpty())

        val states = mutableListOf<SyncState>()
        backgroundScope.launch { sync.state.collect { states += it } }
        runCurrent()
        sync.addToThisAccount()
        runCurrent()

        assertEquals(listOf(SyncState.AnotherAccount, SyncState.Working, SyncState.InStep), states)
        assertEquals(2, live())
        assertEquals(setOf("user-1"), setOf(garage.marks?.account, memory.marks?.account))
    }

    @Test
    fun aSecondYesDoesNotForgetWhatThisAccountAlreadyAgreedOn() = runTest {
        syncedByAnotherUser()
        starts()
        sync.addToThisAccount()
        runCurrent()
        garage.delete(car)

        sync.addToThisAccount()
        runCurrent()

        assertTrue(garage.parts.isEmpty())
        assertTrue(server.live(StoreName.Garage).isEmpty())
    }

    @Test
    fun aYesThatCannotBeSavedIsAskedForAgain() = runTest {
        syncedByAnotherUser()
        starts()
        garage.canSave = false

        sync.addToThisAccount()
        runCurrent()

        assertEquals(SyncState.AnotherAccount, sync.state.value)
        assertTrue(log.any { "account_not_changed" in it })
    }

    @Test
    fun anUnexpectedExceptionIsAFailureLoggedByItsClassAndTheRunnerGoesOn() = runTest {
        garage.edit(car, text("Civic"))
        garage.throws = IllegalStateException("Civic 19XFC2F59GE000002")
        starts()
        assertEquals(SyncState.Waiting, sync.state.value)
        assertTrue(log.any { "IllegalStateException" in it })
        assertFalse(log.any { "Civic" in it })

        garage.throws = null
        passes(15.seconds)

        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun aTimeoutThatLeaksOutOfAStoreDoesNotStopTheRunner() = runTest {
        garage.beforeUpdate = { withTimeout(1.seconds) { awaitCancellation() } }
        starts()
        passes(1.seconds)
        assertEquals(SyncState.Waiting, sync.state.value)
        assertTrue(log.any { TimeoutCancellationException::class.simpleName!! in it })

        garage.beforeUpdate = {}
        passes(15.seconds)

        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun anExceptionInTheSignOutDoesNotStopTheRunner() = runTest {
        signedOut = { error("the sign-out broke") }
        server.refusal = SyncAnswer.SignedOut
        starts()
        server.refusal = null

        passes(15.seconds)

        assertEquals(SyncState.InStep, sync.state.value)
    }

    @Test
    fun theLogHoldsNoNamesKeysOrIds() = runTest {
        garage.edit(car, text("Civic"))
        memory.edit(fact, text("likes jazz"))
        starts()
        server.refusal = offline
        passes(1.hours)

        val secrets = listOf("Civic", "jazz", "car", "fact", "user-1", "key-1") + StoreName.entries.flatMap { server.rows(it).keys }
        assertTrue(log.isNotEmpty())
        assertEquals(emptyList(), log.filter { line -> secrets.any { it in line } })
    }
}
