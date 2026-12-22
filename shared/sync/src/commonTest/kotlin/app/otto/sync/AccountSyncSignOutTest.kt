package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSyncSignOutTest : SyncBench() {
    private fun marked() = listOf(garage, memory).map { it.marks?.signedOut }

    private fun saves() = garage.saves + memory.saves

    private suspend fun TestScope.inStepWithACar() {
        garage.edit(car, text("Civic"))
        starts()
        assertEquals(SyncState.InStep, sync.state.value)
    }

    private fun TestScope.signs(on: Boolean) {
        signedIn.value = on
        runCurrent()
    }

    private suspend fun syncedBefore(account: String) {
        val before = FakeSyncServer().also { it.account = account }
        AccountRound(listOf(garage, memory), before, FakeCipher(), "build-1") {}.run()
    }

    @Test
    fun signingOutMarksEachStoreOnceAndSigningInClearsIt() = runTest {
        inStepWithACar()
        assertEquals(listOf<Boolean?>(false, false), marked())
        val before = saves()

        signs(on = false)

        assertEquals(listOf<Boolean?>(true, true), marked())
        assertEquals(before + 2, saves())
        signs(on = true)
        assertEquals(listOf<Boolean?>(false, false), marked())
    }

    @Test
    fun aStartWithNoOneSignedInMarksWhatADeadProcessDidNotAndNothingTwice() = runTest {
        syncedBefore("user-1")
        signedIn.value = false
        val before = saves()

        starts()
        assertEquals(listOf<Boolean?>(true, true), marked())
        assertEquals(before + 2, saves())

        backgroundScope.launch { sync.run() }
        runCurrent()
        assertEquals(before + 2, saves())
    }

    @Test
    fun aPhoneThatNeverSyncedIsNotMarked() = runTest {
        garage.edit(car, text("Civic"))
        signedIn.value = false

        starts()

        assertEquals(listOf(null, null), marked())
        assertEquals(0, saves())
    }

    @Test
    fun aRoundThatFindsAnotherAccountMarksTheStoresOfTheOldOneOnce() = runTest {
        garage.edit(car, text("Civic"))
        memory.edit(fact, text("likes jazz"))
        syncedBefore("user-0")
        val before = saves()

        starts()
        passes(1.hours)

        assertEquals(SyncState.AnotherAccount, sync.state.value)
        assertEquals(listOf<Boolean?>(true, true), marked())
        assertEquals(before + 2, saves())
    }

    @Test
    fun aMarkThatCannotBeSavedIsSavedBeforeTheNextRound() = runTest {
        inStepWithACar()
        garage.canSave = false
        signs(on = false)
        garage.delete(car)
        signs(on = true)
        assertEquals(SyncState.Waiting, sync.state.value)
        assertEquals(1, live())

        garage.canSave = true
        passes(15.seconds)

        assertEquals(SyncState.InStep, sync.state.value)
        assertEquals(setOf(car), garage.parts.keys)
        assertEquals(1, live())
    }

    @Test
    fun theLastRoundSendsADeleteThatWaits() = runTest {
        inStepWithACar()
        garage.delete(car)

        sync.sendWhatWaits()

        assertEquals(0, live())
        assertEquals(0, currentTime)
    }

    @Test
    fun theLastRoundAsksForNothingWhenNothingWaits() = runTest {
        inStepWithACar()
        val before = server.requests

        sync.sendWhatWaits()

        assertEquals(before, server.requests)
    }

    @Test
    fun theLastRoundRunsWhenItIsNotKnownWhetherSomethingWaits() = runTest {
        garage.edit(car, text("Civic"))

        sync.sendWhatWaits()

        assertEquals(1, live())
    }

    @Test
    fun theLastRoundRunsWhenAPushHasNoAnswer() = runTest {
        inStepWithACar()
        garage.edit(car, text("Accord"))
        server.beforeAnswer = { request -> offline.takeIf { request == "push" } }
        passes(10.seconds)
        garage.edit(car, text("Civic"))
        assertEquals(1, assertNotNull(garage.marks).unanswered.size)
        server.beforeAnswer = { null }

        sync.sendWhatWaits()

        assertEquals(emptyList(), assertNotNull(garage.marks).unanswered)
    }

    @Test
    fun theLastRoundEndsAfterTenSeconds() = runTest {
        inStepWithACar()
        garage.delete(car)
        server.beforeAnswer = { null.also { delay(5.minutes) } }
        val before = currentTime

        sync.sendWhatWaits()

        assertEquals(10.seconds.inWholeMilliseconds, currentTime - before)
    }

    @Test
    fun aHoldEndsTheLastRoundAtOnce() = runTest {
        inStepWithACar()
        garage.delete(car)
        server.beforeAnswer = { null.also { delay(5.minutes) } }
        val last = launch { sync.sendWhatWaits() }
        passes(2.seconds)

        sync.held { runCurrent() }

        assertFalse(last.isActive)
        assertEquals(2.seconds.inWholeMilliseconds, currentTime)
    }

    @Test
    fun nothingIsSentAsTheLastRoundWithNoOneSignedIn() = runTest {
        signedIn.value = false
        starts()
        garage.edit(car, text("Civic"))

        sync.sendWhatWaits()

        assertEquals(0, server.requests)
    }

    @Test
    fun aYesWithNoOneSignedInChangesNothing() = runTest {
        garage.edit(car, text("Civic"))
        syncedBefore("user-0")
        starts()
        assertEquals(SyncState.AnotherAccount, sync.state.value)
        val before = garage.marks

        signedIn.value = false
        repeat(2) {
            sync.addToThisAccount()
            runCurrent()
            assertEquals(before, garage.marks)
            assertEquals(SyncState.Off, sync.state.value)
        }
    }

    @Test
    fun aYesForOneAccountIsNoYesForTheNext() = runTest {
        garage.edit(car, text("Civic"))
        syncedBefore("user-0")
        starts()
        server.refusal = offline
        sync.addToThisAccount()
        signs(on = false)
        server.refusal = null
        server.account = "user-2"
        server.keyId = "key-2"

        signs(on = true)

        assertEquals("user-1", garage.marks?.account)
        assertEquals(SyncState.AnotherAccount, sync.state.value)
        assertTrue(server.pushes.isEmpty())
    }
}
