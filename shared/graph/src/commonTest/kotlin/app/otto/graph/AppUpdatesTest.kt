package app.otto.graph

import app.otto.backend.WantedBuilds
import app.otto.voice.UpdateWaiting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdatesTest {
    private var wanted = WantedBuilds(minimum = null, recommended = null, storeUrl = STORE)
    private var backendDown = false
    private var storeHasIt = true
    private var storeAnswersAfter = Duration.ZERO
    private val declined = MemoryDeclinedBuild()
    private val appShown = MutableStateFlow(true)
    private val busy = MutableStateFlow(false)
    private val log = mutableListOf<String>()
    private val seen = mutableListOf<UpdatePrompt?>()

    private fun TestScope.updates(build: Int = 10): AppUpdates {
        val store = AppStore {
            delay(storeAnswersAfter)
            storeHasIt
        }
        val ports = UpdatePorts({ if (backendDown) error("no network") else wanted }, store, declined)
        val updates = AppUpdates(build, ports, appShown, busy) { log += it }
        backgroundScope.launch { updates.run() }
        backgroundScope.launch { updates.prompt.collect { seen += it } }
        runCurrent()
        return updates
    }

    private fun TestScope.openTheAppAgain() {
        appShown.value = false
        runCurrent()
        appShown.value = true
        runCurrent()
    }

    private val required = UpdatePrompt(UpdateNeed.Required, 11, STORE)
    private val recommended = UpdatePrompt(UpdateNeed.Recommended, 12, STORE)

    @Test
    fun noBuildSetAsksNobody() = runTest {
        updates()
        assertEquals(null, seen.last())
    }

    @Test
    fun aBuildBelowTheMinimumMustUpdate() = runTest {
        wanted = WantedBuilds(minimum = 11, recommended = 12, storeUrl = STORE)
        updates(build = 10)
        assertEquals(required, seen.last())
    }

    @Test
    fun theMinimumBuildItselfIsOnlyRecommendedTheNewerOne() = runTest {
        wanted = WantedBuilds(minimum = 11, recommended = 12, storeUrl = STORE)
        updates(build = 11)
        assertEquals(recommended, seen.last())
    }

    @Test
    fun theRecommendedBuildIsAskedNothing() = runTest {
        wanted = WantedBuilds(minimum = 11, recommended = 12, storeUrl = STORE)
        updates(build = 12)
        assertEquals(null, seen.last())
    }

    @Test
    fun aBackendThatCannotBeReachedBlocksNobody() = runTest {
        wanted = wanted.copy(minimum = 11)
        backendDown = true
        updates()
        assertEquals(null, seen.last())
        assertTrue(log.single().startsWith("app_update check failed"), "logged $log")
    }

    @Test
    fun aStoreWithNoUpdateForThisPhoneBlocksNobody() = runTest {
        wanted = wanted.copy(minimum = 11)
        storeHasIt = false
        updates()
        assertEquals(null, seen.last())
    }

    @Test
    fun theStoreIsAskedAgainTheNextTimeTheAppOpens() = runTest {
        wanted = wanted.copy(minimum = 11)
        storeHasIt = false
        updates()
        storeHasIt = true
        openTheAppAgain()
        assertEquals(required, seen.last())
    }

    @Test
    fun aBlockedPhoneThatGoesOfflineIsLetBackIn() = runTest {
        wanted = wanted.copy(minimum = 11)
        updates()
        backendDown = true
        openTheAppAgain()
        assertEquals(null, seen.last())
    }

    @Test
    fun notNowHoldsWhileAnotherCheckIsStillRunning() = runTest {
        wanted = wanted.copy(recommended = 12)
        val updates = updates()
        storeAnswersAfter = 5.seconds
        openTheAppAgain()
        updates.notNow()
        testScheduler.advanceTimeBy(6.seconds)
        assertEquals(null, seen.last())
    }

    @Test
    fun aMinimumLoweredAgainLetsThePhoneBackIn() = runTest {
        wanted = wanted.copy(minimum = 11)
        updates()
        wanted = wanted.copy(minimum = null)
        openTheAppAgain()
        assertEquals(null, seen.last())
    }

    @Test
    fun aCallOrADriveHoldsThePromptUntilItEnds() = runTest {
        wanted = wanted.copy(minimum = 11)
        busy.value = true
        updates()
        assertEquals(listOf<UpdatePrompt?>(null), seen)
        busy.value = false
        runCurrent()
        assertEquals(required, seen.last())
        busy.value = true
        runCurrent()
        assertEquals(null, seen.last())
    }

    @Test
    fun notNowKeepsARecommendedUpdateQuietUntilANewerOneIsRecommended() = runTest {
        wanted = wanted.copy(recommended = 12)
        updates().notNow()
        openTheAppAgain()
        assertEquals(null, seen.last())
        wanted = wanted.copy(recommended = 13)
        openTheAppAgain()
        assertEquals(recommended.copy(wantedBuild = 13), seen.last())
    }

    @Test
    fun notNowCannotWaiveARequiredUpdate() = runTest {
        wanted = wanted.copy(minimum = 11)
        updates().notNow()
        openTheAppAgain()
        assertEquals(required, seen.last())
        assertEquals(null, declined.read())
    }

    @Test
    fun aDeclinedUpdateIsStillWaiting() = runTest {
        wanted = wanted.copy(recommended = 12)
        val updates = updates()
        assertEquals(UpdateWaiting.Ready, updates.waiting)
        updates.notNow()
        assertEquals(UpdateWaiting.Ready, updates.waiting)
    }

    @Test
    fun aRequiredUpdateIsWaitingDuringACallThatHoldsItsPrompt() = runTest {
        wanted = wanted.copy(minimum = 11)
        busy.value = true
        assertEquals(UpdateWaiting.Required, updates().waiting)
    }

    @Test
    fun noUpdateIsWaitingOnlyAfterACheckThatWorked() = runTest {
        appShown.value = false
        val updates = updates()
        assertEquals(UpdateWaiting.NotKnown, updates.waiting)
        openTheAppAgain()
        assertEquals(UpdateWaiting.None, updates.waiting)
        backendDown = true
        openTheAppAgain()
        assertEquals(UpdateWaiting.NotKnown, updates.waiting)
    }

    private companion object {
        const val STORE = "https://testflight.apple.com/join/otto"
    }
}

private class MemoryDeclinedBuild : DeclinedBuild {
    private var kept: Int? = null

    override fun read(): Int? = kept

    override fun keep(build: Int) {
        kept = build
    }
}
