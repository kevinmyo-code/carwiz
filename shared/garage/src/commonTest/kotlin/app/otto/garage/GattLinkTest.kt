@file:OptIn(ExperimentalUuidApi::class, ExperimentalCoroutinesApi::class)

package app.otto.garage

import app.otto.obd.AdapterStart
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.openAdapter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.ExperimentalUuidApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

class GattLinkTest {
    private val batteryLevel = GattCharacteristic(gattUuid("180F"), gattUuid("2A19"), GattProperty.READ or GattProperty.NOTIFY)
    private val vgateNotify = GattCharacteristic(gattUuid("FFF0"), gattUuid("FFF1"), GattProperty.NOTIFY)
    private val vgateWrite = GattCharacteristic(gattUuid("FFF0"), gattUuid("FFF2"), GattProperty.WRITE)

    @Test
    fun anAdapterAnswersThroughTheLinkWhenItsRepliesArriveInPieces() = runTest {
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(FakeGattPeer(notificationSize = 3), DebugLog.Off)).value
        val start = link.openAdapter { it }
        assertIs<AdapterStart.Open>(start)
    }

    @Test
    fun theLinkListensOnTheSerialNotifyEnd() = runTest {
        val peer = FakeGattPeer(characteristics = listOf(batteryLevel, vgateWrite, vgateNotify))
        GattLink.open(peer, DebugLog.Off)
        assertEquals(listOf(vgateNotify), peer.listenedTo)
    }

    @Test
    fun anAdapterThatNeverConnectsCouldNotBeReached() = runTest {
        val opened = GattLink.open(FakeGattPeer(connectTakes = 1.minutes), DebugLog.Off)
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), opened)
    }

    @Test
    fun aRefusedConnectionCouldNotBeReached() = runTest {
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), GattLink.open(FakeGattPeer(connects = false), DebugLog.Off))
    }

    @Test
    fun failedDiscoveryCouldNotBeReached() = runTest {
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), GattLink.open(FakeGattPeer(characteristics = null), DebugLog.Off))
    }

    @Test
    fun aDiscoveryThatNeverAnswersCouldNotBeReached() = runTest {
        val opened = GattLink.open(FakeGattPeer(discoveryTakes = 1.minutes), DebugLog.Off)
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), opened)
        assertEquals(GattLink.DISCOVERY.inWholeMilliseconds, testScheduler.currentTime)
    }

    @Test
    fun aDeviceWithoutASerialPairIsNotAnAdapter() = runTest {
        assertEquals(Connection.Failed(ScanProblem.NotAnAdapter), GattLink.open(FakeGattPeer(characteristics = listOf(batteryLevel)), DebugLog.Off))
    }

    @Test
    fun notificationsThatAreNeverConfirmedStillOpenTheLink() = runTest {
        assertIs<Connection.Open<GattLink>>(GattLink.open(FakeGattPeer(listens = null), DebugLog.Off))
    }

    @Test
    fun writesAreCutToThePeersLimit() = runTest {
        val peer = FakeGattPeer(limit = 24)
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        link.write("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ\r".encodeToByteArray())
        assertEquals(listOf(24, 13), peer.chunks.map { it.size })
    }

    @Test
    fun aLimitBelowTheBleDefaultStillWritesTwentyBytes() = runTest {
        val peer = FakeGattPeer(limit = 0)
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        link.write("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ\r".encodeToByteArray())
        assertEquals(listOf(20, 17), peer.chunks.map { it.size })
    }

    @Test
    fun aWriteEndThatTakesResponsesIsWrittenWithAcknowledgement() = runTest {
        val peer = FakeGattPeer(characteristics = listOf(vgateNotify, vgateWrite))
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        link.write("ATZ\r".encodeToByteArray())
        assertEquals(listOf(true), peer.acknowledged)
    }

    @Test
    fun aWriteEndWithoutResponsesIsWrittenWithoutAcknowledgement() = runTest {
        val peer = FakeGattPeer()
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        link.write("ATZ\r".encodeToByteArray())
        assertEquals(listOf(false), peer.acknowledged)
    }

    @Test
    fun aRefusedWriteClosesTheLink() = runTest {
        val peer = FakeGattPeer()
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        peer.writes = false
        assertFailsWith<LinkClosedException> { link.write("ATZ\r".encodeToByteArray()) }
    }

    @Test
    fun aWriteThatNeverFinishesClosesTheLink() = runTest {
        val peer = FakeGattPeer()
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        peer.writes = null
        assertFailsWith<LinkClosedException> { link.write("ATZ\r".encodeToByteArray()) }
        assertEquals(GattLink.WRITE_ACK.inWholeMilliseconds, testScheduler.currentTime)
    }

    @Test
    fun aDropInTheMiddleOfAReplyEndsTheIncomingBytes() = runTest {
        val peer = FakeGattPeer(notificationSize = 3)
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        link.write("ATZ\r".encodeToByteArray())
        val pieces = mutableListOf<String>()
        link.incoming.collect { piece ->
            pieces += piece.decodeToString()
            peer.drop()
        }
        assertEquals(listOf("ELM"), pieces)
    }

    @Test
    fun aDropBetweenTheChunksOfAWriteClosesTheLinkAndSendsNoMore() = runTest {
        val peer = FakeGattPeer(limit = 24, dropsAfterChunks = 1)
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        assertFailsWith<LinkClosedException> { link.write("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ\r".encodeToByteArray()) }
        assertEquals(listOf(24), peer.chunks.map { it.size })
    }

    @Test
    fun aWriteAfterADropClosesTheLink() = runTest {
        val peer = FakeGattPeer()
        val link = assertIs<Connection.Open<GattLink>>(GattLink.open(peer, DebugLog.Off)).value
        peer.drop()
        assertFailsWith<LinkClosedException> { link.write("ATZ\r".encodeToByteArray()) }
        assertEquals(emptyList(), peer.chunks)
    }
}
