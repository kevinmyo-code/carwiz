package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class AdapterLinkUseTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vLink = NearbyAdapter("22:33", "V-LINK")

    @Test
    fun usingAnAdapterConnectsAndHoldsItWithoutReadingTheCar() = runTest {
        val (radio, link) = openLink(DebugLog.Off)
        link.use(obdLink, known = null)
        testScheduler.runCurrent()
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(obdLink, link.held.first())
        assertEquals(0, radio.links.single().sent.count { it == "03" })
    }

    @Test
    fun usingAnotherAdapterClosesTheFirstAndSwitches() = runTest {
        val (radio, link) = openLink(DebugLog.Off)
        link.use(obdLink, known = null)
        testScheduler.runCurrent()
        link.use(vLink, known = null)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(LinkState.Connected(vLink), link.state.value)
        assertEquals(vLink, link.held.first())
        assertEquals(listOf(radio.links[0]), radio.closed)
        assertEquals(listOf(obdLink, vLink), radio.connected)
    }

    @Test
    fun usingTheHeldAdapterAgainKeepsItsLink() = runTest {
        val (radio, link) = openLink(DebugLog.Off)
        link.use(obdLink, known = null)
        testScheduler.runCurrent()
        link.use(obdLink, known = null)
        testScheduler.runCurrent()
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun releasingAUsedAdapterLeavesTheLinkIdle() = runTest {
        val (radio, link) = openLink(DebugLog.Off)
        link.use(obdLink, known = null)
        testScheduler.runCurrent()
        link.release()
        testScheduler.runCurrent()
        assertEquals(LinkState.Idle, link.state.value)
        assertEquals(null, link.held.first())
        assertEquals(radio.links, radio.closed)
    }

    @Test
    fun aScanAfterUseReadsOverTheSameLink() = runTest {
        val (radio, link) = openLink(DebugLog.Off)
        link.use(obdLink, known = null)
        testScheduler.runCurrent()
        assertIs<ScanOutcome.Scanned>(assertIs<Connection.Open<ScanOutcome>>(link.scan(obdLink, known = null)).value)
        assertEquals(listOf(obdLink), radio.connected)
    }
}
