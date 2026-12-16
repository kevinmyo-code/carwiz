@file:OptIn(ExperimentalUuidApi::class)

package app.otto.garage

import app.otto.garage.GattProperty.INDICATE as PROPERTY_INDICATE
import app.otto.garage.GattProperty.NOTIFY as PROPERTY_NOTIFY
import app.otto.garage.GattProperty.READ as PROPERTY_READ
import app.otto.garage.GattProperty.WRITE as PROPERTY_WRITE
import app.otto.garage.GattProperty.WRITE_NO_RESPONSE as PROPERTY_WRITE_NO_RESPONSE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class SerialEndsTest {
    private fun short(hex: String) = Uuid.parse("0000$hex-0000-1000-8000-00805F9B34FB")
    private fun char(service: Uuid, uuid: Uuid, properties: Int) = GattCharacteristic(service, uuid, properties)

    private val genericAccess = short("1800")
    private val deviceName = char(genericAccess, short("2A00"), PROPERTY_READ)

    @Test
    fun hm10CloneUsesOneCharacteristicBothWays() {
        val serial = char(short("FFE0"), short("FFE1"), PROPERTY_NOTIFY or PROPERTY_WRITE_NO_RESPONSE)
        assertEquals(SerialEnds(serial, serial), serialEnds(listOf(deviceName, serial)))
    }

    @Test
    fun vgateCloneSplitsNotifyAndWrite() {
        val notify = char(short("FFF0"), short("FFF1"), PROPERTY_NOTIFY)
        val write = char(short("FFF0"), short("FFF2"), PROPERTY_WRITE)
        assertEquals(SerialEnds(notify, write), serialEnds(listOf(deviceName, write, notify)))
    }

    @Test
    fun nordicUartIsKnown() {
        val service = Uuid.parse("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val write = char(service, Uuid.parse("6E400002-B5A3-F393-E0A9-E50E24DCCA9E"), PROPERTY_WRITE)
        val notify = char(service, Uuid.parse("6E400003-B5A3-F393-E0A9-E50E24DCCA9E"), PROPERTY_NOTIFY)
        assertEquals(SerialEnds(notify, write), serialEnds(listOf(write, notify)))
    }

    @Test
    fun knownLayoutWinsOverAnEarlierUnknownOne() {
        val vendorService = Uuid.parse("E7810A71-73AE-499D-8C15-FAA9AEF0C3F2")
        val vendor = char(vendorService, Uuid.parse("BEF8D6C9-9C21-4C9E-B632-BD58C1009F9F"), PROPERTY_NOTIFY or PROPERTY_WRITE)
        val serial = char(short("FFE0"), short("FFE1"), PROPERTY_NOTIFY or PROPERTY_WRITE)
        assertEquals(SerialEnds(serial, serial), serialEnds(listOf(vendor, serial)))
    }

    @Test
    fun unknownLayoutFallsBackToTheFirstNotifyAndTheFirstWrite() {
        val vendorService = Uuid.parse("E7810A71-73AE-499D-8C15-FAA9AEF0C3F2")
        val notify = char(vendorService, Uuid.parse("BEF8D6C9-9C21-4C9E-B632-BD58C1009F9F"), PROPERTY_INDICATE)
        val write = char(vendorService, Uuid.parse("BEF8D6C9-9C21-4C9E-B632-BD58C1009FA0"), PROPERTY_WRITE_NO_RESPONSE)
        assertEquals(SerialEnds(notify, write), serialEnds(listOf(deviceName, notify, write)))
    }

    @Test
    fun knownServiceMissingItsWriteEndFallsBack() {
        val notify = char(short("FFF0"), short("FFF1"), PROPERTY_NOTIFY)
        val write = char(short("FFF0"), short("FFF3"), PROPERTY_WRITE)
        assertEquals(SerialEnds(notify, write), serialEnds(listOf(notify, write)))
    }

    @Test
    fun deviceWithoutASerialPairIsNotAnAdapter() {
        assertNull(serialEnds(listOf(deviceName, char(short("180F"), short("2A19"), PROPERTY_NOTIFY))))
    }

    @Test
    fun writesAreCutToTheNegotiatedSize() {
        val chunks = "ATSP0\rATDPN\r".encodeToByteArray().writeChunks(maxWrite = 5)
        assertEquals(listOf("ATSP0", "\rATDP", "N\r"), chunks.map { it.decodeToString() })
    }

    @Test
    fun maxWriteFollowsTheMtuButNeverDropsBelowTheBleDefault() {
        assertEquals(20, maxWriteFor(mtu = 23))
        assertEquals(244, maxWriteFor(mtu = 247))
        assertEquals(20, maxWriteFor(mtu = 10))
    }

    @Test
    fun maxWriteFollowsThePhonesLimitButNeverDropsBelowTheBleDefault() {
        assertEquals(182, maxWriteForLimit(182))
        assertEquals(20, maxWriteForLimit(0))
    }

    @Test
    fun shortUuidsAreWidenedToTheBluetoothBase() {
        assertEquals(short("FFE1"), gattUuid("FFE1"))
        assertEquals(Uuid.parse("0000FFE1-0000-1000-8000-00805F9B34FB"), gattUuid("0000FFE1"))
        assertEquals(Uuid.parse("6E400003-B5A3-F393-E0A9-E50E24DCCA9E"), gattUuid("6E400003-B5A3-F393-E0A9-E50E24DCCA9E"))
    }
}
