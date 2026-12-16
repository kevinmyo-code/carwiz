@file:OptIn(ExperimentalUuidApi::class)

package app.otto.garage

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object GattProperty {
    // CONSTRAINT: the Bluetooth Core spec fixes these bits, and Android's PROPERTY_ flags and iOS's CBCharacteristicProperties use the same values, so each radio passes its properties through unchanged.
    const val READ = 0x02
    const val WRITE_NO_RESPONSE = 0x04
    const val WRITE = 0x08
    const val NOTIFY = 0x10
    const val INDICATE = 0x20
}

data class GattCharacteristic(val service: Uuid, val uuid: Uuid, val properties: Int) {
    val notifies: Boolean get() = properties and (GattProperty.NOTIFY or GattProperty.INDICATE) != 0
    val writes: Boolean get() = properties and (GattProperty.WRITE or GattProperty.WRITE_NO_RESPONSE) != 0
}

data class SerialEnds(val notify: GattCharacteristic, val write: GattCharacteristic)

private data class SerialLayout(val service: Uuid, val notify: Uuid, val write: Uuid)

private fun bleUuid(short: String): Uuid = Uuid.parse("0000$short-0000-1000-8000-00805F9B34FB")

private val knownLayouts = listOf(
    SerialLayout(bleUuid("FFE0"), notify = bleUuid("FFE1"), write = bleUuid("FFE1")),
    SerialLayout(bleUuid("FFF0"), notify = bleUuid("FFF1"), write = bleUuid("FFF2")),
    SerialLayout(
        Uuid.parse("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"),
        notify = Uuid.parse("6E400003-B5A3-F393-E0A9-E50E24DCCA9E"),
        write = Uuid.parse("6E400002-B5A3-F393-E0A9-E50E24DCCA9E"),
    ),
)

fun serialEnds(characteristics: List<GattCharacteristic>): SerialEnds? {
    fun find(service: Uuid, uuid: Uuid) = characteristics.firstOrNull { it.service == service && it.uuid == uuid }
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
private const val SHORT_UUID = 4
private const val MEDIUM_UUID = 8

fun maxWriteFor(mtu: Int): Int = maxOf(mtu - ATT_HEADER, DEFAULT_MAX_WRITE)

fun maxWriteForLimit(limit: Int): Int = maxOf(limit, DEFAULT_MAX_WRITE)

fun gattUuid(text: String): Uuid = when (text.length) {
    SHORT_UUID -> bleUuid(text)
    MEDIUM_UUID -> Uuid.parse("$text-0000-1000-8000-00805F9B34FB")
    else -> Uuid.parse(text)
}

fun ByteArray.writeChunks(maxWrite: Int): List<ByteArray> =
    (indices step maxWrite).map { copyOfRange(it, minOf(it + maxWrite, size)) }
