package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AdapterLinkTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vLink = NearbyAdapter("22:33", "V-LINK")
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun TestScope.openLink(): Pair<FakeRadio, AdapterLink> {
        val start = testScheduler.timeSource.markNow()
        val radio = FakeRadio(now = { start.elapsedNow().inWholeMilliseconds })
        val link = AdapterLink(radio, log)
        backgroundScope.launch { link.run() }
        return radio to link
    }

    private fun gapsInSeconds(radio: FakeRadio) = radio.attemptsAt.zipWithNext { a, b -> (b - a) / 1_000 }

    @Test
    fun theLinkStaysOpenAfterAScan() = runTest {
        val (radio, link) = openLink()
        assertIs<ScanOutcome.Scanned>(assertIs<Connection.Open<ScanOutcome>>(link.scan(obdLink, known = null)).value)
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(emptyList(), radio.closed)
    }

    @Test
    fun aNewScanReusesTheOpenLinkAndSession() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        val again = link.scan(obdLink, known = null)
        assertIs<ScanOutcome.Scanned>(assertIs<Connection.Open<ScanOutcome>>(again).value)
        assertEquals(listOf(obdLink), radio.connected)
        assertEquals(1, radio.links.single().sent.count { it == "ATZ" })
        assertEquals(2, radio.links.single().sent.count { it == "03" })
    }

    @Test
    fun aDroppedLinkReconnectsAfterTheFirstWaitAndLogsTheAttempt() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.links.single().drop()
        testScheduler.runCurrent()
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), link.state.value)
        testScheduler.advanceTimeBy(5.seconds + 1.seconds)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(2, radio.links.size)
        assertEquals(listOf(5L), gapsInSeconds(radio))
        assertTrue("Otto/Ble link 00:11 dropped" in lines, lines.joinToString("\n"))
        assertTrue("Otto/Ble link 00:11 attempt 1 in 5s after LinkLost" in lines, lines.joinToString("\n"))
        assertTrue(lines.count { it == "Otto/Ble link 00:11 connected" } == 2, lines.joinToString("\n"))
    }

    @Test
    fun theWaitBetweenAttemptsDoublesUpToTwoMinutes() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(listOf(5L, 10L, 20L, 40L, 80L, 120L, 120L), gapsInSeconds(radio).take(7))
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 9), link.state.value)
        assertTrue("Otto/Ble link 00:11 attempt 7 in 2m after CouldNotConnect" in lines, lines.joinToString("\n"))
    }

    @Test
    fun aLinkThatDropsDuringAScanIsLostForThatScanAndReconnects() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.links.single().dropsOn = "03"
        assertEquals(Connection.Open(ScanOutcome.LinkLost), link.scan(obdLink, known = null))
        testScheduler.advanceTimeBy(6.seconds)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun aScanAskedAsTheLinkDropsIsToldTheLinkWasLost() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.links.single().drop()
        val scan = async { link.scan(obdLink, known = null) }
        testScheduler.advanceTimeBy(10.minutes)
        assertTrue(scan.isCompleted, "the scan is still waiting")
        assertEquals(Connection.Failed(ScanProblem.LinkLost), scan.await())
    }

    @Test
    fun aScanFailedByADropSeesTheLinkAlreadyReconnecting() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.closeTakes = 1.seconds
        radio.links.single().drop()
        testScheduler.runCurrent()
        val seen = async(Dispatchers.Unconfined) {
            link.scan(obdLink, known = null)
            link.state.value
        }
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), seen.await())
    }

    @Test
    fun aScanWhileReconnectingTriesAtOnce() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        testScheduler.advanceTimeBy(6.seconds)
        radio.refuse = null
        assertIs<Connection.Open<ScanOutcome>>(link.scan(obdLink, known = null))
        assertEquals(listOf(5L, 1L), gapsInSeconds(radio))
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun aScanWhileTheAdapterIsAwaySaysWhyAndReconnectingGoesOn() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        testScheduler.runCurrent()
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), link.scan(obdLink, known = null))
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 2), link.state.value)
    }

    @Test
    fun aFirstConnectThatFailsIsLostAndNotRetried() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.CouldNotConnect
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), link.scan(obdLink, known = null))
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.CouldNotConnect), link.state.value)
        assertEquals(null, link.held.first())
        assertEquals(1, radio.attemptsAt.size)
    }

    @Test
    fun aScanAfterTheLinkIsLostConnectsAgain() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.CouldNotConnect
        link.scan(obdLink, known = null)
        radio.refuse = null
        assertIs<Connection.Open<ScanOutcome>>(link.scan(obdLink, known = null))
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun aRestoredAdapterThatCannotConnectKeepsTheHoldAndTriesAgain() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.CouldNotConnect
        link.restore(obdLink, known = null)
        testScheduler.runCurrent()
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), link.state.value)
        assertEquals(obdLink, link.held.first())
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(listOf(5L, 10L, 20L, 40L, 80L, 120L, 120L), gapsInSeconds(radio).take(7))
    }

    @Test
    fun aRestoredAdapterAwayAtStartIsConnectedByARetryOnceItAppears() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.CouldNotConnect
        link.restore(obdLink, known = null)
        testScheduler.advanceTimeBy(1.minutes)
        radio.refuse = null
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(1, radio.links.size)
        assertEquals(emptyList(), radio.closed)
    }

    @Test
    fun releasingARestoredAdapterThatNeverConnectedStopsTheRetriesAndForgetsIt() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.CouldNotConnect
        link.restore(obdLink, known = null)
        testScheduler.advanceTimeBy(1.minutes)
        val tried = radio.attemptsAt.size
        link.release()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(tried, radio.attemptsAt.size)
        assertEquals(LinkState.Idle, link.state.value)
        assertEquals(null, link.held.first())
    }

    @Test
    fun aRestoredAdapterWithoutPermissionStopsTryingButStaysHeld() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.NotAllowed
        link.restore(obdLink, known = null)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAllowed), link.state.value)
        assertEquals(obdLink, link.held.first())
        assertEquals(1, radio.attemptsAt.size)
    }

    @Test
    fun aLinkThatLosesItsPermissionStopsReconnectingButStaysHeld() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.NotAllowed
        radio.links.single().drop()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAllowed), link.state.value)
        assertEquals(obdLink, link.held.first())
        assertEquals(2, radio.attemptsAt.size)
    }

    @Test
    fun aPickWithoutPermissionIsNotHeld() = runTest {
        val (radio, link) = openLink()
        radio.refuse = ScanProblem.NotAllowed
        assertEquals(Connection.Failed(ScanProblem.NotAllowed), link.scan(obdLink, known = null))
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAllowed), link.state.value)
        assertEquals(null, link.held.first())
    }

    @Test
    fun aDeviceThatTurnsOutNotToBeAnAdapterStopsReconnecting() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.NotAnAdapter
        radio.links.single().drop()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAnAdapter), link.state.value)
        assertEquals(2, radio.attemptsAt.size)
    }

    @Test
    fun pickingAnotherAdapterClosesTheOldLinkAndStopsItsReconnects() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        link.scan(vLink, known = null)
        assertEquals(listOf(radio.links[0]), radio.closed)
        radio.links[1].drop()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(listOf(obdLink), radio.connected.filter { it == obdLink })
        assertEquals(LinkState.Connected(vLink), link.state.value)
    }

    @Test
    fun aScanForAnAdapterPickedOverBeforeItConnectsIsToldTheLinkWasLost() = runTest {
        val (_, link) = openLink()
        val first = async { link.scan(obdLink, known = null) }
        val second = async { link.scan(vLink, known = null) }
        assertEquals(Connection.Failed(ScanProblem.LinkLost), first.await())
        assertIs<Connection.Open<ScanOutcome>>(second.await())
    }

    @Test
    fun aRefreshWhileAnotherAdapterIsPickedLeavesThePickAlone() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        val pick = async { link.scan(vLink, known = null) }
        val refresh = async { link.scanOpenLink(obdLink) }
        assertIs<ScanOutcome.Scanned>(assertIs<Connection.Open<ScanOutcome>>(pick.await()).value)
        assertEquals(Connection.Failed(ScanProblem.LinkLost), refresh.await())
        assertEquals(listOf(obdLink, vLink), radio.connected)
        assertEquals(LinkState.Connected(vLink), link.state.value)
    }

    @Test
    fun aRefreshWhileReconnectingWaitsOutTheBackoff() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.links.single().drop()
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(Connection.Failed(ScanProblem.LinkLost), link.scanOpenLink(obdLink))
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(listOf(5L), gapsInSeconds(radio))
    }

    @Test
    fun aRefreshAfterTheLinkIsLostDoesNotConnectAgain() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.NotAnAdapter
        radio.links.single().drop()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(Connection.Failed(ScanProblem.LinkLost), link.scanOpenLink(obdLink))
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(2, radio.attemptsAt.size)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAnAdapter), link.state.value)
    }

    @Test
    fun leavingClosesTheLink() = runTest {
        val radio = FakeRadio()
        val link = AdapterLink(radio, log)
        val running = launch { link.run() }
        link.scan(obdLink, known = null)
        running.cancel()
        testScheduler.runCurrent()
        assertEquals(radio.links, radio.closed)
    }

    @Test
    fun releasingClosesTheLinkAndLeavesItIdle() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        link.release()
        testScheduler.runCurrent()
        assertEquals(LinkState.Idle, link.state.value)
        assertEquals(radio.links, radio.closed)
        assertTrue("Otto/Ble link 00:11 released" in lines, lines.joinToString("\n"))
    }

    @Test
    fun aRestoredAdapterIsHeldBeforeTheLinkStartsAndNotAfterARelease() = runTest {
        val link = AdapterLink(FakeRadio(), log)
        link.restore(obdLink, known = null)
        assertEquals(LinkState.Idle, link.state.value)
        assertEquals(obdLink, link.held.first())
        link.release()
        assertEquals(null, link.held.first())
    }

    @Test
    fun releasingStopsTheReconnects() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        testScheduler.advanceTimeBy(6.seconds)
        link.release()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(2, radio.attemptsAt.size)
        assertEquals(LinkState.Idle, link.state.value)
    }

    @Test
    fun aScanAfterReleaseConnectsAgain() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        link.release()
        assertIs<Connection.Open<ScanOutcome>>(link.scan(obdLink, known = null))
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(2, radio.links.size)
    }

    @Test
    fun aRefreshAfterReleaseDoesNotConnect() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = null)
        link.release()
        testScheduler.runCurrent()
        assertEquals(Connection.Failed(ScanProblem.LinkLost), link.scanOpenLink(obdLink))
        assertEquals(1, radio.attemptsAt.size)
    }

    @Test
    fun theSavedProfileIsUsedForTheFirstConnect() = runTest {
        val (radio, link) = openLink()
        link.scan(obdLink, known = cloneProfile)
        assertTrue("ATL0" !in radio.links.single().sent)
    }

    @Test
    fun aReconnectUsesTheProfileLearnedOnTheLastConnect() = runTest {
        val (radio, link) = openLink()
        radio.replies = healthyCar + ("ATL0" to "?")
        link.scan(obdLink, known = null)
        assertTrue("ATL0" in radio.links[0].sent)
        radio.links[0].drop()
        testScheduler.advanceTimeBy(6.seconds)
        assertTrue("ATL0" !in radio.links[1].sent)
    }
}
