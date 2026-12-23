package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LinkEnd
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LinkDropsTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vLink = NearbyAdapter("22:33", "V-LINK")
    private val allowed = MutableStateFlow(true)

    private fun time(ms: Long) = Instant.fromEpochMilliseconds(ms)

    private suspend fun TestScope.connected(): Triple<FakeRadio, AdapterLink, LinkDrops> {
        val drops = LinkDrops { time(currentTime) }
        val (radio, link) = openLink(DebugLog.Off, allowed, drops = drops)
        link.scan(obdLink, known = null)
        return Triple(radio, link, drops)
    }

    @Test
    fun aBrokenLinkIsKeptWithWhatTheNextTryHitAndWhenItCameBack() = runTest {
        val (radio, _, drops) = connected()
        val brokeAt = currentTime
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.single().drop()
        runCurrent()
        assertEquals(listOf(LinkDrop(time(brokeAt), LinkEnd.BluetoothBroke)), drops.all)
        delay(6.seconds)
        assertEquals(ScanProblem.CouldNotConnect, drops.all.single().nextTryFailed)
        assertNull(drops.all.single().backAt)
        radio.refuse = ScanProblem.AdapterSilent
        delay(11.seconds)
        radio.refuse = null
        delay(1.minutes)
        assertEquals(listOf(LinkDrop(time(brokeAt), LinkEnd.BluetoothBroke, ScanProblem.CouldNotConnect, time(radio.attemptsAt.last()))), drops.all)
    }

    @Test
    fun anAdapterThatStopsAnsweringIsKeptAsThatAndNotAsABrokenLink() = runTest {
        val (radio, link, drops) = connected()
        radio.links.single().silent = true
        link.scan(obdLink, known = null)
        runCurrent()
        assertEquals(LinkEnd.AdapterStoppedAnswering, drops.all.single().end)
    }

    @Test
    fun theUsersOwnReleaseIsNotADrop() = runTest {
        val (_, link, drops) = connected()
        link.release()
        delay(1.minutes)
        assertEquals(emptyList(), drops.all)
    }

    @Test
    fun aPausedAppIsNotADrop() = runTest {
        val (_, link, drops) = connected()
        allowed.value = false
        delay(1.minutes)
        assertEquals(LinkState.Paused(obdLink), link.state.value)
        allowed.value = true
        delay(1.minutes)
        assertEquals(LinkState.Connected(obdLink), link.state.value)
        assertEquals(emptyList(), drops.all)
    }

    @Test
    fun aFirstConnectThatFailsIsNotADrop() = runTest {
        val drops = LinkDrops { time(currentTime) }
        val (radio, link) = openLink(DebugLog.Off, drops = drops)
        radio.refuse = ScanProblem.CouldNotConnect
        link.scan(obdLink, known = null)
        assertEquals(emptyList(), drops.all)
    }

    @Test
    fun anotherAdapterStartsWithNoDrops() = runTest {
        val (radio, link, drops) = connected()
        radio.links.single().drop()
        delay(1.minutes)
        assertEquals(1, drops.all.size)
        link.scan(vLink, known = null)
        assertEquals(emptyList(), drops.all)
    }

    @Test
    fun onlyTheNewestDropsAreKept() = runTest {
        val (radio, _, drops) = connected()
        val brokeAt = List(LinkDrops.KEPT + 2) {
            radio.links.last().drop()
            currentTime.also { delay(1.minutes) }
        }
        assertEquals(brokeAt.takeLast(LinkDrops.KEPT).map(::time), drops.all.map { it.at })
    }
}
