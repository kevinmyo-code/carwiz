package app.otto.ble

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import app.otto.garage.Connection
import app.otto.garage.GattLink
import app.otto.garage.ScanProblem
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [AckingGatt::class])
class BluetoothGattPeerTest {
    private val address = "00:11:22:33:44:55"
    private val log = DebugLog { _, _ -> }
    private val command = "ATZ\r".encodeToByteArray()

    private var serialProperties = BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_WRITE
    private var mtuReply: GattReply = GattReply.With(517)
    private var discoveryReply: GattReply = GattReply.With(BluetoothGatt.GATT_SUCCESS)
    private var writeAck: GattReply = GattReply.With(BluetoothGatt.GATT_SUCCESS)
    private var descriptorAck: GattReply = GattReply.With(BluetoothGatt.GATT_SUCCESS)
    private var connectStatuses = listOf(BluetoothGatt.GATT_SUCCESS)
    private val dials = mutableListOf<AckingGatt>()
    private lateinit var gatt: AckingGatt

    private fun bleUuid(short: String): UUID = UUID.fromString("0000$short-0000-1000-8000-00805F9B34FB")

    private fun adapter(): BluetoothDevice {
        val serial = BluetoothGattCharacteristic(bleUuid("FFE1"), serialProperties, BluetoothGattCharacteristic.PERMISSION_WRITE)
            .apply { addDescriptor(BluetoothGattDescriptor(bleUuid("2902"), BluetoothGattDescriptor.PERMISSION_WRITE)) }
        val service = BluetoothGattService(bleUuid("FFE0"), BluetoothGattService.SERVICE_TYPE_PRIMARY).apply { addCharacteristic(serial) }
        val device = RuntimeEnvironment.getApplication().getSystemService(BluetoothManager::class.java).adapter.getRemoteDevice(address)
        shadowOf(device).setGattConnectionInterceptor { real ->
            gatt = Shadow.extract<AckingGatt>(real)
            gatt.mtuReply = mtuReply
            gatt.discoveryReply = discoveryReply
            gatt.writeAck = writeAck
            gatt.descriptorAck = descriptorAck
            gatt.addDiscoverableService(service)
            gatt.allowCharacteristicNotification(serial)
            dials += gatt
            when (val status = connectStatuses.getOrElse(dials.lastIndex) { BluetoothGatt.GATT_SUCCESS }) {
                BluetoothGatt.GATT_SUCCESS -> gatt.notifyConnection(address)
                else -> gatt.refuseConnection(status)
            }
        }
        return device
    }

    private suspend fun open(): Connection<GattLink> {
        val peer = assertNotNull(BluetoothGattPeer.connectGatt(RuntimeEnvironment.getApplication(), adapter(), log))
        return GattLink.open(peer, log)
    }

    private suspend fun openLink(): GattLink = assertIs<Connection.Open<GattLink>>(open()).value

    @Test
    fun acknowledgedWriteGoesThrough() = runTest {
        openLink().write(command)
    }

    @Test
    fun writeThatIsNeverAcknowledgedLosesTheLink() = runTest {
        writeAck = GattReply.Never
        val link = openLink()
        assertFailsWith<LinkClosedException> { link.write(command) }
    }

    @Test
    fun writeAcknowledgedWithAnErrorLosesTheLink() = runTest {
        writeAck = GattReply.With(BluetoothGatt.GATT_WRITE_NOT_PERMITTED)
        val link = openLink()
        assertFailsWith<LinkClosedException> { link.write(command) }
    }

    @Test
    fun notifySetupAcknowledgedWithAnErrorStillOpens() = runTest {
        descriptorAck = GattReply.With(BluetoothGatt.GATT_WRITE_NOT_PERMITTED)
        openLink().write(command)
    }

    @Test
    fun notifySetupThatIsNeverAcknowledgedStillOpens() = runTest {
        descriptorAck = GattReply.Never
        openLink().write(command)
    }

    @Test
    fun writesAreCutToTheNegotiatedMtu() = runTest {
        mtuReply = GattReply.With(185)
        openLink().write(ByteArray(300))
        assertEquals(listOf(182, 118), gatt.writes.map { it.bytes.size })
    }

    @Test
    fun anMtuThatIsNeverNegotiatedWritesTheBleDefault() = runTest {
        mtuReply = GattReply.Never
        openLink().write(ByteArray(50))
        assertEquals(listOf(20, 20, 10), gatt.writes.map { it.bytes.size })
    }

    @Test
    fun aRefusedDiscoveryCouldNotConnect() = runTest {
        discoveryReply = GattReply.With(BluetoothGatt.GATT_FAILURE)
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), open())
    }

    @Test
    fun aNotifyEndIsListenedToWithNotifications() = runTest {
        openLink()
        assertContentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE, gatt.descriptorValues.single())
    }

    @Test
    fun aNotifyEndThatOnlyIndicatesIsListenedToWithIndications() = runTest {
        serialProperties = BluetoothGattCharacteristic.PROPERTY_INDICATE or BluetoothGattCharacteristic.PROPERTY_WRITE
        openLink()
        assertContentEquals(BluetoothGattDescriptor.ENABLE_INDICATION_VALUE, gatt.descriptorValues.single())
    }

    @Test
    fun aWriteEndWithoutResponsesWritesWithoutWaitingForAnAcknowledgement() = runTest {
        serialProperties = BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE
        writeAck = GattReply.Never
        openLink().write(command)
        assertEquals(listOf(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE), gatt.writes.map { it.type })
    }

    @Test
    fun aDisconnectEndsTheIncomingBytes() = runTest {
        val link = openLink()
        gatt.drop()
        assertEquals(emptyList(), link.incoming.toList())
    }

    @Test
    fun aWriteAfterADisconnectLosesTheLinkWithoutSending() = runTest {
        val link = openLink()
        gatt.drop()
        assertFailsWith<LinkClosedException> { link.write(command) }
        assertEquals(emptyList(), gatt.writes)
    }

    @Test
    fun aDisconnectFailsAWriteWaitingForItsAcknowledgementAtOnce() = runTest {
        writeAck = GattReply.Drop
        val link = openLink()
        assertFailsWith<LinkClosedException> { link.write(command) }
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun aDisconnectFailsANotifySetupAtOnce() = runTest {
        descriptorAck = GattReply.Drop
        val link = openLink()
        assertEquals(0L, testScheduler.currentTime)
        assertFailsWith<LinkClosedException> { link.write(command) }
    }

    @Test
    fun aDisconnectDuringTheMtuExchangeCouldNotConnectAtOnce() = runTest {
        mtuReply = GattReply.Drop
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), open())
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun aConnectThatFailsWithStatus133IsRetriedOnAFreshGatt() = runTest {
        connectStatuses = listOf(GATT_ERROR)
        openLink().write(command)
        assertEquals(2, dials.size)
        assertTrue(dials.first().isClosed)
    }

    @Test
    fun aConnectThatKeepsFailingWithStatus133CouldNotConnectAfterThreeTries() = runTest {
        connectStatuses = List(5) { GATT_ERROR }
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), open())
        assertEquals(3, dials.size)
    }

    @Test
    fun aConnectRefusedForAnotherReasonIsNotRetried() = runTest {
        connectStatuses = listOf(BluetoothGatt.GATT_FAILURE)
        assertEquals(Connection.Failed(ScanProblem.CouldNotConnect), open())
        assertEquals(1, dials.size)
    }

    @Test
    fun aChunkWaitsForTheCallbackOfTheChunkBeforeIt() = runTest {
        serialProperties = BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE
        writeAck = GattReply.Held(BluetoothGatt.GATT_SUCCESS)
        val link = openLink()
        val writing = async { link.write(ByteArray(600)) }
        advanceTimeBy(1.seconds)
        assertEquals(1, gatt.writes.size)
        gatt.answerHeld()
        writing.await()
        assertEquals(listOf(514, 86), gatt.writes.map { it.bytes.size })
    }

    @Test
    fun aWriteWaitsForANotifySetupThatIsStillUnanswered() = runTest {
        descriptorAck = GattReply.Held(BluetoothGatt.GATT_SUCCESS)
        val link = openLink()
        val writing = async { link.write(command) }
        advanceTimeBy(1.seconds)
        assertEquals(emptyList(), gatt.writes)
        gatt.answerHeld()
        writing.await()
        assertEquals(1, gatt.writes.size)
    }

    private companion object {
        const val GATT_ERROR = 133
    }
}
