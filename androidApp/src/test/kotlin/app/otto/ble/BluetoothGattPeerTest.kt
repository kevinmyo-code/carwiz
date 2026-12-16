package app.otto.ble

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import app.otto.garage.Connection
import app.otto.garage.GattLink
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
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
    private val serial = BluetoothGattCharacteristic(
        bleUuid("FFE1"),
        BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_WRITE,
        BluetoothGattCharacteristic.PERMISSION_WRITE,
    ).apply { addDescriptor(BluetoothGattDescriptor(bleUuid("2902"), BluetoothGattDescriptor.PERMISSION_WRITE)) }
    private val service = BluetoothGattService(bleUuid("FFE0"), BluetoothGattService.SERVICE_TYPE_PRIMARY).apply { addCharacteristic(serial) }
    private val log = DebugLog { _, _ -> }

    private var writeAck: GattAck = GattAck.With(BluetoothGatt.GATT_SUCCESS)
    private var descriptorAck: GattAck = GattAck.With(BluetoothGatt.GATT_SUCCESS)

    private fun bleUuid(short: String): UUID = UUID.fromString("0000$short-0000-1000-8000-00805F9B34FB")

    private fun adapter(): BluetoothDevice {
        val device = RuntimeEnvironment.getApplication().getSystemService(BluetoothManager::class.java).adapter.getRemoteDevice(address)
        shadowOf(device).setGattConnectionInterceptor { real ->
            val gatt = Shadow.extract<AckingGatt>(real)
            gatt.writeAck = writeAck
            gatt.descriptorAck = descriptorAck
            gatt.addDiscoverableService(service)
            gatt.allowCharacteristicNotification(serial)
            gatt.notifyConnection(address)
        }
        return device
    }

    private suspend fun openLink(): GattLink {
        val peer = assertNotNull(BluetoothGattPeer.connectGatt(RuntimeEnvironment.getApplication(), adapter(), log))
        return assertIs<Connection.Open<GattLink>>(GattLink.open(peer, log)).value
    }

    @Test
    fun acknowledgedWriteGoesThrough() = runTest {
        openLink().write("ATZ\r".encodeToByteArray())
    }

    @Test
    fun writeThatIsNeverAcknowledgedLosesTheLink() = runTest {
        writeAck = GattAck.Never
        val link = openLink()
        assertFailsWith<LinkClosedException> { link.write("ATZ\r".encodeToByteArray()) }
    }

    @Test
    fun writeAcknowledgedWithAnErrorLosesTheLink() = runTest {
        writeAck = GattAck.With(BluetoothGatt.GATT_WRITE_NOT_PERMITTED)
        val link = openLink()
        assertFailsWith<LinkClosedException> { link.write("ATZ\r".encodeToByteArray()) }
    }

    @Test
    fun notifySetupAcknowledgedWithAnErrorStillOpens() = runTest {
        descriptorAck = GattAck.With(BluetoothGatt.GATT_WRITE_NOT_PERMITTED)
        openLink().write("ATZ\r".encodeToByteArray())
    }

    @Test
    fun notifySetupThatIsNeverAcknowledgedStillOpens() = runTest {
        descriptorAck = GattAck.Never
        openLink().write("ATZ\r".encodeToByteArray())
    }
}
