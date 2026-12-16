package app.otto.ble

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel

internal class GattEvents(private val log: DebugLog) : BluetoothGattCallback() {
    val received = Channel<ByteArray>(Channel.UNLIMITED)
    val connected = CompletableDeferred<Boolean>()
    val mtu = CompletableDeferred<Int?>()
    val discovered = CompletableDeferred<Boolean>()
    val notifying = CompletableDeferred<Int>()

    @Volatile
    var disconnected = false
        private set

    private val writeAck = AtomicReference(CompletableDeferred<Int>())

    fun expectWrite(): CompletableDeferred<Int> = CompletableDeferred<Int>().also {
        writeAck.set(it)
        if (disconnected) it.complete(BluetoothGatt.GATT_FAILURE)
    }

    override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
        log.write(LogTopic.Ble, "state status=$status newState=$newState")
        if (newState == BluetoothProfile.STATE_CONNECTED) {
            connected.complete(status == BluetoothGatt.GATT_SUCCESS)
        } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
            failEverythingPending()
        }
    }

    private fun failEverythingPending() {
        disconnected = true
        log.write(LogTopic.Ble, "disconnected, failing every pending operation")
        connected.complete(false)
        mtu.complete(null)
        discovered.complete(false)
        notifying.complete(BluetoothGatt.GATT_FAILURE)
        writeAck.get().complete(BluetoothGatt.GATT_FAILURE)
        received.close()
    }

    override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
        log.write(LogTopic.Ble, "mtu $mtu status=$status")
        this.mtu.complete(if (status == BluetoothGatt.GATT_SUCCESS) mtu else null)
    }

    override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
        log.write(LogTopic.Ble, "services discovered status=$status")
        discovered.complete(status == BluetoothGatt.GATT_SUCCESS)
    }

    override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
        log.write(LogTopic.Ble, "notifications on status=$status")
        notifying.complete(status)
    }

    override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
        writeAck.get().complete(status)
    }

    override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
        received.trySend(value.copyOf())
    }

    @Deprecated("Called instead of the value overload before Android 13")
    @Suppress("DEPRECATION")
    override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        characteristic.value?.let { received.trySend(it.copyOf()) }
    }
}
