package app.otto.ble

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresPermission
import app.otto.garage.Connection
import app.otto.garage.GattCharacteristic
import app.otto.garage.ScanProblem
import app.otto.garage.maxWriteFor
import app.otto.garage.serialEnds
import app.otto.garage.writeChunks
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.toKotlinUuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withTimeoutOrNull

internal class BleLink private constructor(
    private val gatt: BluetoothGatt,
    private val writeEnd: BluetoothGattCharacteristic,
    private val events: GattEvents,
    private val maxWrite: Int,
    private val log: DebugLog,
) : ByteLink {
    override val incoming: Flow<ByteArray> = events.received.receiveAsFlow()

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override suspend fun write(bytes: ByteArray) {
        val acknowledged = writeEnd.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0
        val type = if (acknowledged) BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT else BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        for (chunk in bytes.writeChunks(maxWrite)) {
            if (events.disconnected) throw LinkClosedException()
            val ack = events.expectWrite()
            if (!gatt.send(writeEnd, chunk, type)) {
                log.write(LogTopic.Ble, "write refused for ${chunk.size} bytes")
                throw LinkClosedException()
            }
            if (!acknowledged) {
                delay(UNACKNOWLEDGED_PACE)
                continue
            }
            val status = withTimeoutOrNull(WRITE_ACK) { ack.await() }
            if (status != BluetoothGatt.GATT_SUCCESS) {
                log.write(LogTopic.Ble, "write not acknowledged: status=$status")
                throw LinkClosedException()
            }
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun close() {
        log.write(LogTopic.Ble, "close ${gatt.device.address}")
        gatt.disconnect()
        gatt.close()
        events.received.close()
    }

    companion object {
        private const val LARGEST_MTU = 517
        private const val DEFAULT_MTU = 23
        private val CONNECT = 12.seconds
        private val MTU_REPLY = 3.seconds
        private val DISCOVERY = 5.seconds
        private val NOTIFY_SETUP = 3.seconds
        private val WRITE_ACK = 5.seconds
        private val UNACKNOWLEDGED_PACE = 10.milliseconds
        private val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        suspend fun open(context: Context, device: BluetoothDevice, log: DebugLog): Connection<BleLink> {
            val events = GattEvents(log)
            log.write(LogTopic.Ble, "connect ${device.address}")
            val gatt = device.connectGatt(context, false, events, BluetoothDevice.TRANSPORT_LE)
                ?: return Connection.Failed(ScanProblem.CouldNotConnect).also { log.write(LogTopic.Ble, "connectGatt returned null") }
            val opened = try {
                setUp(gatt, events, log)
            } catch (cancelled: CancellationException) {
                gatt.close()
                throw cancelled
            }
            if (opened is Connection.Failed) {
                log.write(LogTopic.Ble, "connect failed: ${opened.problem}")
                gatt.disconnect()
                gatt.close()
            }
            return opened
        }

        @OptIn(ExperimentalUuidApi::class)
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        private suspend fun setUp(gatt: BluetoothGatt, events: GattEvents, log: DebugLog): Connection<BleLink> {
            if (withTimeoutOrNull(CONNECT) { events.connected.await() } != true) return Connection.Failed(ScanProblem.CouldNotConnect)
            val mtu = if (gatt.requestMtu(LARGEST_MTU)) withTimeoutOrNull(MTU_REPLY) { events.mtu.await() } ?: DEFAULT_MTU else DEFAULT_MTU
            if (!gatt.discoverServices() || withTimeoutOrNull(DISCOVERY) { events.discovered.await() } != true) {
                return Connection.Failed(ScanProblem.CouldNotConnect)
            }
            val characteristics = gatt.services.flatMap { it.characteristics }
            characteristics.forEach { log.write(LogTopic.Ble, "gatt ${it.service.uuid} ${it.uuid} properties=${it.properties}") }
            val ends = serialEnds(characteristics.map { GattCharacteristic(it.service.uuid.toKotlinUuid(), it.uuid.toKotlinUuid(), it.properties) })
                ?: return Connection.Failed(ScanProblem.NotAnAdapter)
            fun real(end: GattCharacteristic) = characteristics.first { it.service.uuid.toKotlinUuid() == end.service && it.uuid.toKotlinUuid() == end.uuid }
            val notifyEnd = real(ends.notify)
            log.write(LogTopic.Ble, "serial notify=${ends.notify.uuid} write=${ends.write.uuid} mtu=$mtu")
            enableNotifications(gatt, notifyEnd, events, log)
            return Connection.Open(BleLink(gatt, real(ends.write), events, maxWriteFor(mtu), log))
        }

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        private suspend fun enableNotifications(gatt: BluetoothGatt, notifyEnd: BluetoothGattCharacteristic, events: GattEvents, log: DebugLog) {
            gatt.setCharacteristicNotification(notifyEnd, true)
            val cccd = notifyEnd.getDescriptor(CCCD) ?: return
            val value = if (notifyEnd.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) {
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            } else {
                BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            }
            val status = if (gatt.send(cccd, value)) withTimeoutOrNull(NOTIFY_SETUP) { events.notifying.await() } else null
            if (status != BluetoothGatt.GATT_SUCCESS) log.write(LogTopic.Ble, "notifications not acknowledged: status=$status, opening anyway")
        }
    }
}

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

private class GattEvents(private val log: DebugLog) : BluetoothGattCallback() {
    val received = Channel<ByteArray>(Channel.UNLIMITED)
    val connected = CompletableDeferred<Boolean>()
    val mtu = CompletableDeferred<Int>()
    val discovered = CompletableDeferred<Boolean>()
    val notifying = CompletableDeferred<Int>()

    @Volatile
    var disconnected = false
        private set

    private val writeAck = AtomicReference(CompletableDeferred<Int>())

    fun expectWrite(): CompletableDeferred<Int> = CompletableDeferred<Int>().also(writeAck::set)

    override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
        log.write(LogTopic.Ble, "state status=$status newState=$newState")
        if (newState == BluetoothProfile.STATE_CONNECTED) {
            connected.complete(status == BluetoothGatt.GATT_SUCCESS)
        } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
            disconnected = true
            connected.complete(false)
            discovered.complete(false)
            received.close()
        }
    }

    override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
        log.write(LogTopic.Ble, "mtu $mtu status=$status")
        if (status == BluetoothGatt.GATT_SUCCESS) this.mtu.complete(mtu)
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
