package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AdapterLinkSleepTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vLink = NearbyAdapter("22:33", "V-LINK")
    private val inUse = MutableStateFlow(false)
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private suspend fun TestScope.awayAfterAConnect(): Pair<FakeRadio, AdapterLink> {
        val (radio, link) = openLink(log, inUse = inUse)
        link.scan(obdLink, known = null)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        testScheduler.runCurrent()
        return radio to link
    }

    @Test
    fun aDroppedLinkThatFailsForTenMinutesFallsAsleepStopsTryingAndStaysHeld() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
        val tried = radio.attemptsAt.size
        testScheduler.advanceTimeBy(60.minutes)
        assertEquals(tried, radio.attemptsAt.size)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
        assertEquals(obdLink, link.held.first())
        assertTrue(lines.any { it.startsWith("Otto/Ble link 00:11 asleep after 10m") }, lines.joinToString("\n"))
    }

    @Test
    fun aRestoredAdapterAwayForTenMinutesFallsAsleepAndStaysHeld() = runTest {
        val (radio, link) = openLink(log)
        radio.refuse = ScanProblem.CouldNotConnect
        link.restore(obdLink, known = null)
        testScheduler.advanceTimeBy(10.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
        assertEquals(obdLink, link.held.first())
    }

    @Test
    fun aConnectBeforeTenMinutesStartsTheClockAgain() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(8.minutes)
        radio.refuse = null
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(9.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
    }

    @Test
    fun wakingStartsTheTriesAgainAtOnceWithAFreshBackoff() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        val asleepAt = radio.attemptsAt.size
        link.wake()
        testScheduler.runCurrent()
        assertEquals(asleepAt + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), link.state.value)
        testScheduler.advanceTimeBy(5.seconds + 1.seconds)
        assertEquals(5L, gapsInSeconds(radio).last())
        radio.refuse = null
        testScheduler.advanceTimeBy(11.seconds)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertTrue("Otto/Ble link 00:11 woken" in lines, lines.joinToString("\n"))
    }

    @Test
    fun aWokenLinkFallsAsleepAgainAfterAnotherTenMinutes() = runTest {
        val (_, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        link.wake()
        testScheduler.advanceTimeBy(9.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
    }

    @Test
    fun aScanOfTheSleepingAdapterWakesItAndSaysWhyItFailed() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), link.scan(obdLink, known = null))
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), link.state.value)
        radio.refuse = null
        assertIs<ScanOutcome.Scanned>(assertIs<Connection.Open<ScanOutcome>>(link.scan(obdLink, known = null)).value)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun wakingALinkThatIsStillTryingLeavesItsBackoffAlone() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(1.minutes)
        val before = link.state.value
        val tried = radio.attemptsAt.size
        link.wake()
        testScheduler.runCurrent()
        assertEquals(before, link.state.value)
        assertEquals(tried, radio.attemptsAt.size)
    }

    @Test
    fun releasingASleepingLinkLeavesItIdleAndForgetsIt() = runTest {
        val (_, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        link.release()
        testScheduler.runCurrent()
        assertEquals(LinkState.Idle, link.state.value)
        assertEquals(null, link.held.first())
    }

    @Test
    fun aLinkInUseKeepsTryingAndFallsAsleepAtTheNextFailureOnceItIsNot() = runTest {
        inUse.value = true
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(30.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        assertEquals(120L, gapsInSeconds(radio).last())
        inUse.value = false
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
    }

    @Test
    fun aLinkThatComesIntoUseWhileAsleepWakes() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        val tried = radio.attemptsAt.size
        inUse.value = true
        testScheduler.runCurrent()
        assertEquals(tried + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), link.state.value)
    }

    @Test
    fun aLinkThatComesIntoUseWhileWaitingToReconnectTriesAtOnce() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(3.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        val tried = radio.attemptsAt.size
        radio.refuse = null
        inUse.value = true
        testScheduler.runCurrent()
        assertEquals(tried + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun aSleepingLinkSeenNearbyByThePhoneTriesAtOnceAndReconnects() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        val tried = radio.attemptsAt.size
        radio.refuse = null
        link.nearby("00:11")
        testScheduler.runCurrent()
        assertEquals(tried + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertTrue("Otto/Ble link 00:11 seen nearby by the phone" in lines, lines.joinToString("\n"))
    }

    @Test
    fun anotherAdapterSeenNearbyLeavesASleepingLinkAsleep() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        val tried = radio.attemptsAt.size
        link.nearby("22:33")
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(tried, radio.attemptsAt.size)
        assertEquals(LinkState.Asleep(obdLink), link.state.value)
    }

    @Test
    fun aLinkWaitingToReconnectSeenNearbyTriesAtOnce() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(3.minutes)
        assertIs<LinkState.Reconnecting>(link.state.value)
        val tried = radio.attemptsAt.size
        radio.refuse = null
        link.nearby("00:11")
        testScheduler.runCurrent()
        assertEquals(tried + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
    }

    @Test
    fun aReleasedSleepingLinkIsNotWokenLater() = runTest {
        val (_, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        link.release()
        link.wake()
        testScheduler.runCurrent()
        assertTrue("Otto/Ble link 00:11 woken" !in lines, lines.joinToString("\n"))
        assertEquals(LinkState.Idle, link.state.value)
    }

    @Test
    fun aSleepingLinkReplacedByAnotherPickIsNotWokenLaterAndThePickConnectsOnce() = runTest {
        val (radio, link) = awayAfterAConnect()
        testScheduler.advanceTimeBy(11.minutes)
        radio.refuse = null
        assertIs<Connection.Open<ScanOutcome>>(link.scan(vLink, known = null))
        link.wake()
        testScheduler.runCurrent()
        assertTrue("Otto/Ble link 00:11 woken" !in lines, lines.joinToString("\n"))
        assertEquals(listOf(vLink), radio.connected.filter { it == vLink })
        assertEquals(LinkState.Connected(vLink), link.state.value)
    }
}
