package app.otto.ble

import android.bluetooth.BluetoothGattCharacteristic.PROPERTY_INDICATE
import android.bluetooth.BluetoothGattCharacteristic.PROPERTY_NOTIFY
import android.bluetooth.BluetoothGattCharacteristic.PROPERTY_WRITE
import android.bluetooth.BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE
import java.util.UUID

internal data class GattCharacteristic(val service: UUID, val uuid: UUID, val properties: Int) {
    val notifies: Boolean get() = properties and (PROPERTY_NOTIFY or PROPERTY_INDICATE) != 0
    val writes: Boolean get() = properties and (PROPERTY_WRITE or PROPERTY_WRITE_NO_RESPONSE) != 0
}

internal data class SerialEnds(val notify: GattCharacteristic, val write: GattCharacteristic)

private data class SerialLayout(val service: UUID, val notify: UUID, val write: UUID)

private fun bleUuid(short: String): UUID = UUID.fromString("0000$short-0000-1000-8000-00805F9B34FB")

private val knownLayouts = listOf(
    SerialLayout(bleUuid("FFE0"), notify = bleUuid("FFE1"), write = bleUuid("FFE1")),
    SerialLayout(bleUuid("FFF0"), notify = bleUuid("FFF1"), write = bleUuid("FFF2")),
    SerialLayout(
        UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"),
        notify = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E"),
        write = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E"),
    ),
)

internal fun serialEnds(characteristics: List<GattCharacteristic>): SerialEnds? {
    fun find(service: UUID, uuid: UUID) = characteristics.firstOrNull { it.service == service && it.uuid == uuid }
    for (layout in knownLayouts) {
        val notify = find(layout.service, layout.notify)?.takeIf { it.notifies } ?: continue
        val write = find(layout.service, layout.write)?.takeIf { it.writes } ?: continue
        return SerialEnds(notify, write)
    }
    val notify = characteristics.firstOrNull { it.notifies } ?: return null
    val write = characteristics.firstOrNull { it.writes } ?: return null
    return SerialEnds(notify, write)
}

private const val ATT_HEADER = 3
private const val DEFAULT_MAX_WRITE = 20

internal fun maxWriteFor(mtu: Int): Int = maxOf(mtu - ATT_HEADER, DEFAULT_MAX_WRITE)

internal fun ByteArray.writeChunks(maxWrite: Int): List<ByteArray> =
    (indices step maxWrite).map { copyOfRange(it, minOf(it + maxWrite, size)) }
