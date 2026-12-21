package app.otto.ios

import app.otto.garage.GattCharacteristic
import app.otto.garage.GattPeer
import app.otto.garage.gattUuid
import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCharacteristic
import platform.CoreBluetooth.CBCharacteristicWriteWithResponse
import platform.CoreBluetooth.CBCharacteristicWriteWithoutResponse
import platform.CoreBluetooth.CBPeripheral

internal class CoreBluetoothPeer(
    private val manager: CBCentralManager,
    private val peripheral: CBPeripheral,
    private val central: CentralEvents,
    private val queue: BluetoothQueue,
    log: DebugLog,
) : GattPeer {
    private val address = peripheral.identifier.UUIDString
    private val events = PeerEvents(log)
    private val ends = mutableMapOf<GattCharacteristic, CBCharacteristic>()

    override val received: Flow<ByteArray> = events.received.receiveAsFlow()

    override suspend fun connect(): Boolean = events.ask(queue, whenGone = false) { answer ->
        peripheral.delegate = events
        central.attach(address, events)
        events.expectConnect(answer)
        manager.connectPeripheral(peripheral, null)
    }

    override suspend fun characteristics(): List<GattCharacteristic>? {
        val found = events.ask<List<CBCharacteristic>?>(queue, whenGone = null) { answer ->
            events.expectDiscovery(answer)
            peripheral.discoverServices(null)
        } ?: return null
        return queue.run { found.mapNotNull { end -> gatt(end)?.also { ends[it] = end } } }
    }

    override suspend fun listen(to: GattCharacteristic): Boolean = events.ask(queue, whenGone = false) { answer ->
        val end = ends[to]
        if (end == null) {
            answer.complete(false)
        } else {
            events.expectListening(answer)
            peripheral.setNotifyValue(true, end)
        }
    }

    override suspend fun writeLimit(): Int = queue.run { peripheral.maximumWriteValueLengthForType(CBCharacteristicWriteWithoutResponse).toInt() }

    override suspend fun write(to: GattCharacteristic, chunk: ByteArray, acknowledged: Boolean): Boolean {
        val data = chunk.toNsData()
        return events.ask(queue, whenGone = false) { answer ->
            val end = ends[to]
            when {
                end == null -> answer.complete(false)
                acknowledged -> {
                    events.expectWrite(answer)
                    peripheral.writeValue(data, end, CBCharacteristicWriteWithResponse)
                }
                else -> events.whenReadyToSend(peripheral.canSendWriteWithoutResponse, answer) {
                    peripheral.writeValue(data, end, CBCharacteristicWriteWithoutResponse)
                }
            }
        }
    }

    fun close() {
        queue.post {
            val stillUp = central.detach(address, events)
            manager.cancelPeripheralConnection(peripheral)
            events.dropped()
            if (peripheral.delegate === events) peripheral.delegate = null
            central.standing.attemptEnded(address, inReach = stillUp)
        }
    }

    private fun gatt(end: CBCharacteristic): GattCharacteristic? {
        val service = end.service ?: return null
        return GattCharacteristic(gattUuid(service.UUID.UUIDString), gattUuid(end.UUID.UUIDString), end.properties.toInt())
    }
}
