package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FrameRangesTest {
    private fun frame(vararg values: Pair<LivePid, Reading<Double>>) =
        FreezeFrame.Stored(DtcCode.parse("P0171")!!, values.toMap(), OxygenSensorLayout.Unknown)

    @Test
    fun theVehicleSpeedSaysWhetherTheCarWasIdlingOrDriving() {
        assertEquals(FrameCondition.Idle, frame(LivePid.VehicleSpeed to Reading.Read(0.0), LivePid.EngineSpeed to Reading.Read(2500.0)).condition)
        assertEquals(FrameCondition.Driving, frame(LivePid.VehicleSpeed to Reading.Read(40.0), LivePid.EngineSpeed to Reading.Read(800.0)).condition)
    }

    @Test
    fun withNoVehicleSpeedTheEngineSpeedDecides() {
        assertEquals(FrameCondition.Idle, frame(LivePid.EngineSpeed to Reading.Read(780.0)).condition)
        assertEquals(FrameCondition.Driving, frame(LivePid.VehicleSpeed to Reading.NotRead.NoData, LivePid.EngineSpeed to Reading.Read(1100.0)).condition)
    }

    @Test
    fun withNeitherSpeedTheConditionIsUnknown() {
        assertEquals(FrameCondition.Unknown, frame(LivePid.CoolantTemperature to Reading.Read(88.0), LivePid.EngineSpeed to Reading.NotRead.TimedOut).condition)
    }

    @Test
    fun anUnknownConditionKeepsOnlyARangeThatIdleAndDrivingShare() {
        assertEquals(-10.0..10.0, LivePid.LongTermFuelTrimBank1.frameRange(make = null).normalAt(FrameCondition.Unknown))
        assertEquals(600.0..1000.0, LivePid.EngineSpeed.frameRange(make = null).normalAt(FrameCondition.Idle))
        assertNull(LivePid.EngineSpeed.frameRange(make = null).normalAt(FrameCondition.Driving))
        assertNull(LivePid.EngineSpeed.frameRange(make = null).normalAt(FrameCondition.Unknown))
    }

    @Test
    fun aHondaMayRunCoolerAndABmwHotterThanOtherCars() {
        fun coolant(make: String?) = LivePid.CoolantTemperature.frameRange(make).normalAt(FrameCondition.Driving)
        assertEquals(80.0..105.0, coolant(null))
        assertEquals(80.0..105.0, coolant("Jeep"))
        assertEquals(76.0..105.0, coolant("Honda"))
        assertEquals(80.0..112.0, coolant("BMW"))
    }
}
