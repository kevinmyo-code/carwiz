package app.otto.ble

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresPermission
import app.otto.garage.GattCharacteristic
import app.otto.garage.GattPeer
import app.otto.garage.writeLimitForMtu
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import java.util.UUID
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.toKotlinUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withTimeoutOrNull

internal class BluetoothGattPeer private constructor(
    private val gatt: BluetoothGatt,
    private val events: GattEvents,
    private val log: DebugLog,
) : GattPeer {
    private val queue = GattQueue(log)
    private val ends = mutableMapOf<GattCharacteristic, BluetoothGattCharacteristic>()
    private var mtu = DEFAULT_MTU

    override val received: Flow<ByteArray> = events.received.receiveAsFlow()

    override suspend fun connect(): Boolean = events.connected.await()

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override suspend fun characteristics(): List<GattCharacteristic>? {
        mtu = exchangeMtu()
        val discovered = queue.start({ events.discovered }) { gatt.discoverServices() } ?: return null
        if (!discovered.await()) return null
        return gatt.services.flatMap { it.characteristics }.map { end -> end.toGatt().also { ends.getOrPut(it) { end } } }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override suspend fun listen(to: GattCharacteristic): Boolean {
        val end = ends.getValue(to)
        gatt.setCharacteristicNotification(end, true)
        val cccd = end.getDescriptor(CCCD) ?: return true
        val value = if (to.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        } else {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        }
        val notifying = queue.start({ events.notifying }) { gatt.send(cccd, value) } ?: return false
        return notifying.await() == BluetoothGatt.GATT_SUCCESS
    }

    override suspend fun writeLimit(): Int = writeLimitForMtu(mtu)

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override suspend fun write(to: GattCharacteristic, chunk: ByteArray, acknowledged: Boolean): Boolean {
        if (events.disconnected) return false
        val type = if (acknowledged) BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT else BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        val ack = queue.start(events::expectWrite) { gatt.send(ends.getValue(to), chunk, type) } ?: return false
        if (!acknowledged) return true
        val status = ack.await()
        if (status != BluetoothGatt.GATT_SUCCESS) log.write(LogTopic.Ble, "write not acknowledged: status=$status")
        return status == BluetoothGatt.GATT_SUCCESS
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun close() {
        log.write(LogTopic.Ble, "close ${gatt.device.address}")
        gatt.disconnect()
        gatt.close()
        events.received.close()
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private suspend fun exchangeMtu(): Int {
        val reply = queue.start({ events.mtu }) { gatt.requestMtu(LARGEST_MTU) } ?: return DEFAULT_MTU
        return withTimeoutOrNull(MTU_REPLY) { reply.await() } ?: DEFAULT_MTU
    }

    companion object {
        private const val LARGEST_MTU = 517
        private const val DEFAULT_MTU = 23
        private val MTU_REPLY = 3.seconds
        private val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        fun connectGatt(context: Context, device: BluetoothDevice, log: DebugLog): BluetoothGattPeer? {
            val events = GattEvents(log)
            log.write(LogTopic.Ble, "connect ${device.address}")
            val gatt = device.connectGatt(context, false, events, BluetoothDevice.TRANSPORT_LE)
                ?: return null.also { log.write(LogTopic.Ble, "connectGatt returned null") }
            return BluetoothGattPeer(gatt, events, log)
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun BluetoothGattCharacteristic.toGatt() = GattCharacteristic(service.uuid.toKotlinUuid(), uuid.toKotlinUuid(), properties)

@RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
private fun BluetoothGatt.send(characteristic: BluetoothGattCharacteristic, chunk: ByteArray, type: Int): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        writeCharacteristic(characteristic, chunk, type) == BluetoothStatusCodes.SUCCESS
    } else {
        @Suppress("DEPRECATION")
        characteristic.writeType = type
        @Suppress("DEPRECATION")
        characteristic.value = chunk
        @Suppress("DEPRECATION")
        writeCharacteristic(characteristic)
    }

@RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
private fun BluetoothGatt.send(descriptor: BluetoothGattDescriptor, value: ByteArray): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
    } else {
        @Suppress("DEPRECATION")
        descriptor.value = value
        @Suppress("DEPRECATION")
        writeDescriptor(descriptor)
    }
