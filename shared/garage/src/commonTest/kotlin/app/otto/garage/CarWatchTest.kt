package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class CarWatchTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio()
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val holdFile = MemoryFile()

    private fun TestScope.watch() = CarWatch(backgroundScope, radio, saved, SavedHold(holdFile), now = { at(1_000) }, newId = { CarId("new") })

    private fun codeReads() = radio.links.sumOf { link -> link.sent.count { it == "03" } }

    @Test
    fun theCarIsReadEveryFiveMinutesWithNoScreenOpen() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(1 + 3, codeReads())
    }

    @Test
    fun disconnectClosesTheLinkAndStopsTheReads() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        watch.disconnect()
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(LinkState.Idle, watch.state.value)
        assertEquals(radio.links, radio.closed)
        assertEquals(1, codeReads())
    }

    @Test
    fun aLinkHeldWhenTheAppStopsReconnectsWhenItStartsAgain() = runTest {
        val before = watch()
        before.scanning.read(obdLink, target = null)
        runCurrent()
        val after = CarWatch(backgroundScope, radio, saved, SavedHold(holdFile), now = { at(1_000) }, newId = { CarId("new") })
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), after.state.value)
        assertEquals(listOf(obdLink, obdLink), radio.connected)
    }

    @Test
    fun aLinkTheUserDisconnectedStaysDisconnectedAfterARestart() = runTest {
        val before = watch()
        before.scanning.read(obdLink, target = null)
        before.disconnect()
        runCurrent()
        val after = watch()
        runCurrent()
        assertEquals(LinkState.Idle, after.state.value)
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun aRestoredLinkThatCannotConnectShowsLost() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.LinkLost
        val after = watch()
        runCurrent()
        assertEquals(LinkState.Lost(obdLink, ScanProblem.LinkLost), after.state.value)
        assertEquals(null, SavedHold(holdFile).read())
    }
}
