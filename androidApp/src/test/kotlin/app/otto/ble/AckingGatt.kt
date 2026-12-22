package app.otto.ble

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.os.Build
import android.os.DeadObjectException
import java.util.UUID
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBluetoothGatt

private fun bleUuid(short: String): UUID = UUID.fromString("0000$short-0000-1000-8000-00805F9B34FB")

fun BluetoothDevice.offersSerialPort(
    properties: Int = BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_WRITE,
    dialed: (AckingGatt) -> Unit,
) {
    val serial = BluetoothGattCharacteristic(bleUuid("FFE1"), properties, BluetoothGattCharacteristic.PERMISSION_WRITE)
        .apply { addDescriptor(BluetoothGattDescriptor(bleUuid("2902"), BluetoothGattDescriptor.PERMISSION_WRITE)) }
    val service = BluetoothGattService(bleUuid("FFE0"), BluetoothGattService.SERVICE_TYPE_PRIMARY).apply { addCharacteristic(serial) }
    shadowOf(this).setGattConnectionInterceptor { real ->
        val gatt = Shadow.extract<AckingGatt>(real)
        gatt.addDiscoverableService(service)
        gatt.allowCharacteristicNotification(serial)
        dialed(gatt)
    }
}

sealed interface GattReply {
    data object Never : GattReply
    data object Drop : GattReply
    data object BluetoothProcessGone : GattReply
    data class With(val value: Int) : GattReply
    data class Held(val value: Int) : GattReply
}

data class SentWrite(val bytes: ByteArray, val type: Int)

@Implements(BluetoothGatt::class)
class AckingGatt : ShadowBluetoothGatt() {
    @RealObject
    private lateinit var real: BluetoothGatt

    var mtuReply: GattReply = GattReply.With(517)
    var discoveryReply: GattReply = GattReply.With(BluetoothGatt.GATT_SUCCESS)
    var writeAck: GattReply = GattReply.With(BluetoothGatt.GATT_SUCCESS)
    var descriptorAck: GattReply = GattReply.With(BluetoothGatt.GATT_SUCCESS)
    val writes = mutableListOf<SentWrite>()
    val descriptorValues = mutableListOf<ByteArray>()
    private var heldAnswer: (() -> Unit)? = null
    private val busy get() = heldAnswer != null

    fun drop() = notifyDisconnection(real.device.address)

    fun refuseConnection(status: Int) = gattCallback.onConnectionStateChange(real, status, BluetoothProfile.STATE_DISCONNECTED)

    fun answerHeld() {
        val answer = checkNotNull(heldAnswer) { "no held reply" }
        heldAnswer = null
        answer()
    }

    @Implementation
    override fun requestMtu(mtu: Int): Boolean {
        if (busy) return false
        reply(mtuReply) { gattCallback.onMtuChanged(real, it, BluetoothGatt.GATT_SUCCESS) }
        return true
    }

    @Implementation
    override fun discoverServices(): Boolean {
        if (busy) return false
        val reply = discoveryReply
        if (reply == GattReply.With(BluetoothGatt.GATT_SUCCESS)) return super.discoverServices()
        reply(reply) { gattCallback.onServicesDiscovered(real, it) }
        return true
    }

    @Implementation(minSdk = Build.VERSION_CODES.TIRAMISU)
    override fun writeCharacteristic(characteristic: BluetoothGattCharacteristic, value: ByteArray, writeType: Int): Int {
        if (busy) return BluetoothStatusCodes.ERROR_GATT_WRITE_REQUEST_BUSY
        writes += SentWrite(value.copyOf(), writeType)
        reply(writeAck) { gattCallback.onCharacteristicWrite(real, characteristic, it) }
        return BluetoothStatusCodes.SUCCESS
    }

    @Implementation(minSdk = Build.VERSION_CODES.TIRAMISU)
    override fun writeDescriptor(descriptor: BluetoothGattDescriptor, value: ByteArray): Int {
        if (busy) return BluetoothStatusCodes.ERROR_GATT_WRITE_REQUEST_BUSY
        descriptorValues += value.copyOf()
        reply(descriptorAck) { gattCallback.onDescriptorWrite(real, descriptor, it) }
        return BluetoothStatusCodes.SUCCESS
    }

    private fun reply(reply: GattReply, answer: (Int) -> Unit) = when (reply) {
        GattReply.Never -> Unit
        GattReply.Drop -> drop()
        GattReply.BluetoothProcessGone -> throw RuntimeException(DeadObjectException())
        is GattReply.With -> answer(reply.value)
        is GattReply.Held -> heldAnswer = { answer(reply.value) }
    }
}
