package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OxygenSensorAtTest {
    @Test
    fun twoBanksOfFourPutBankTwoAfterBankOnesFourSensors() {
        val layout = OxygenSensorLayout.TwoBanksOfFour
        assertEquals(LivePid.OxygenSensor1, layout.sensorAt(bank = 1, sensor = 1))
        assertEquals(LivePid.OxygenSensor2, layout.sensorAt(bank = 1, sensor = 2))
        assertEquals(LivePid.OxygenSensor5, layout.sensorAt(bank = 2, sensor = 1))
        assertEquals(LivePid.OxygenSensor6, layout.sensorAt(bank = 2, sensor = 2))
        assertEquals("oxygen sensor bank 2 sensor 2", LivePid.OxygenSensor6.labelIn(layout))
    }

    @Test
    fun fourBanksOfTwoPutBankTwoRightAfterBankOne() {
        val layout = OxygenSensorLayout.FourBanksOfTwo
        assertEquals(LivePid.OxygenSensor3, layout.sensorAt(bank = 2, sensor = 1))
        assertEquals(LivePid.OxygenSensor4, layout.sensorAt(bank = 2, sensor = 2))
        assertNull(layout.sensorAt(bank = 1, sensor = 3))
    }

    @Test
    fun anUnknownLayoutPlacesNoSensor() {
        assertNull(OxygenSensorLayout.Unknown.sensorAt(bank = 1, sensor = 1))
        assertEquals(emptyList(), OxygenSensorLayout.Unknown.lambdaAt(bank = 1, sensor = 1))
    }

    @Test
    fun aWidebandSensorSitsWhereItsNarrowbandPidWouldInTheLayout() {
        assertEquals(listOf(LivePid.WidebandSensor5, LivePid.WidebandCurrentSensor5), OxygenSensorLayout.TwoBanksOfFour.lambdaAt(bank = 2, sensor = 1))
        assertEquals(listOf(LivePid.WidebandSensor3, LivePid.WidebandCurrentSensor3), OxygenSensorLayout.FourBanksOfTwo.lambdaAt(bank = 2, sensor = 1))
        assertEquals("oxygen sensor bank 2 sensor 1 lambda", LivePid.WidebandCurrentSensor5.labelIn(OxygenSensorLayout.TwoBanksOfFour))
    }

    @Test
    fun aBankPastTheEighthSensorHasNoSensor() {
        assertNull(OxygenSensorLayout.TwoBanksOfFour.sensorAt(bank = 3, sensor = 1))
        assertNull(OxygenSensorLayout.TwoBanksOfFour.sensorAt(bank = 0, sensor = 1))
    }
}
