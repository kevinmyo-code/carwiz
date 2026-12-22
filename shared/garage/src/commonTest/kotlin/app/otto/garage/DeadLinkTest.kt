package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private class HangsOnCarRequests(private val link: FakeElmLink) : ByteLink {
    private var hung = false

    override val incoming = link.incoming

    override suspend fun write(bytes: ByteArray) {
        hung = hung || bytes.first().toInt().toChar().isDigit()
        if (!hung) link.write(bytes)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class DeadLinkTest : WatchedDriveTest() {
    private val civic = CarId("civic")
    private val peers = mutableListOf<FakeGattPeer>()

    private suspend fun gattLinkTo(elm: FakeElmLink): GattLink {
        val peer = FakeGattPeer(elm = elm).also(peers::add)
        return assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
    }

    private suspend fun TestScope.overheatsAfterOneWriteEnds(answer: Boolean?) {
        radio.carriedBy = ::gattLinkTo
        connectedWatch()
        delay(1.minutes)
        val peer = peers.last()
        val written = peer.chunks.size
        peer.writes = answer
        while (peer.chunks.size == written) delay(1.seconds)
        delay(6.seconds)
        peer.writes = true
        carSays(coolantAt116)
        delay(1.minutes)
    }

    @Test
    fun anOverheatingEngineStillAlertsAfterOneRefusedWrite() = runTest {
        overheatsAfterOneWriteEnds(answer = false)
        assertEquals<List<DriveAlert>>(listOf(overheating), alerts)
        assertEquals(2, peers.size)
    }

    @Test
    fun anOverheatingEngineStillAlertsAfterOneWriteThatWasNeverAcknowledged() = runTest {
        overheatsAfterOneWriteEnds(answer = null)
        assertEquals<List<DriveAlert>>(listOf(overheating), alerts)
        assertEquals(2, peers.size)
    }

    @Test
    fun aDongleThatStopsAnsweringIsConnectedAgainWithinAMinute() = runTest {
        val watch = connectedWatch()
        radio.links.last().silent = true
        delay(1.minutes)
        assertEquals(2, radio.links.size)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        carSays(coolantAt116)
        delay(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating), alerts)
    }

    @Test
    fun aDongleThatHangsOnEveryCarRequestIsLeftAloneAfterAWhile() = runTest {
        radio.carriedBy = ::HangsOnCarRequests
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        delay(30.minutes)
        assertEquals(LinkState.Asleep(obdLink), watch.state.value)
    }

    @Test
    fun scanNowOnADongleThatStoppedAnsweringReadsTheCarOnTheSecondTap() = runTest {
        garage.update { it.add(civic, "Civic", civicVin) }
        carSays(vinReply(civicVin), *carOff)
        val watch = connectedWatch()
        delay(1.minutes)
        radio.links.last().silent = true
        assertEquals(ScanNow.NoAnswer, watch.scanNow(civic))
        delay(10.seconds)
        assertEquals(ScanNow.Filed(civic), watch.scanNow(civic))
    }

    @Test
    fun aDriveIsReadAfterTheStarterLeavesTheAdapterUnableToSearch() = runTest {
        connectedWatch()
        delay(30.seconds)
        radio.links.single().apply {
            replies += (carCommands + "0100").associateWith { "SEARCHING...\rUNABLE TO CONNECT" }
            afterSent = mapOf("ATZ" to healthyCar + coolantAt116)
        }
        delay(2.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating), alerts)
        assertEquals(1, radio.links.size)
    }
}
