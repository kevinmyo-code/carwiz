package app.otto.ble

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothStatusCodes
import android.os.Build
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadows.ShadowBluetoothGatt

sealed interface GattAck {
    data object Never : GattAck
    data class With(val status: Int) : GattAck
}

@Implements(BluetoothGatt::class)
class AckingGatt : ShadowBluetoothGatt() {
    @RealObject
    private lateinit var real: BluetoothGatt

    var writeAck: GattAck = GattAck.With(BluetoothGatt.GATT_SUCCESS)
    var descriptorAck: GattAck = GattAck.With(BluetoothGatt.GATT_SUCCESS)

    @Implementation(minSdk = Build.VERSION_CODES.TIRAMISU)
    override fun writeCharacteristic(characteristic: BluetoothGattCharacteristic, value: ByteArray, writeType: Int): Int {
        (writeAck as? GattAck.With)?.let { gattCallback.onCharacteristicWrite(real, characteristic, it.status) }
        return BluetoothStatusCodes.SUCCESS
    }

    @Implementation(minSdk = Build.VERSION_CODES.TIRAMISU)
    override fun writeDescriptor(descriptor: BluetoothGattDescriptor, value: ByteArray): Int {
        (descriptorAck as? GattAck.With)?.let { gattCallback.onDescriptorWrite(real, descriptor, it.status) }
        return BluetoothStatusCodes.SUCCESS
    }
}
