package app.otto.garage

import app.otto.model.Fuel
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun aStoppedCarWithItsEngineOffWasNotIdling() {
        assertEquals(FrameCondition.Unknown, frame(LivePid.VehicleSpeed to Reading.Read(0.0), LivePid.EngineSpeed to Reading.Read(0.0)).condition)
    }

    private fun idling(coolant: Double) = frame(
        LivePid.VehicleSpeed to Reading.Read(0.0),
        LivePid.EngineSpeed to Reading.Read(700.0),
        LivePid.CoolantTemperature to Reading.Read(coolant),
    )

    private fun LivePid.normalFor(frame: FreezeFrame.Stored, fuel: Fuel? = Fuel.Gasoline) = frameRange(make = null).normalFor(frame.values, fuel)

    private val warmIdleInTheMakersOwnLists = mapOf(
        "2005 Corvette 6.0" to mapOf(
            LivePid.EngineSpeed to 500.0..700.0,
            LivePid.MassAirFlow to 1.0..9.0,
            LivePid.EngineLoad to 20.0..25.0,
            LivePid.TimingAdvance to 15.0..20.0,
            LivePid.OxygenSensor1 to 0.01..1.0,
        ),
        "2006 Silverado 6.0" to mapOf(LivePid.EngineSpeed to 500.0..700.0, LivePid.MassAirFlow to 1.0..9.0, LivePid.EngineLoad to 1.0..4.0),
        "2007 Yaris 1.5" to mapOf(
            LivePid.EngineSpeed to 550.0..750.0,
            LivePid.MassAirFlow to 1.0..3.0,
            LivePid.EngineLoad to 10.0..30.0,
            LivePid.TimingAdvance to 0.0..14.0,
            LivePid.WidebandSensor1 to 0.8..1.2,
        ),
        "2008 Tundra 5.7" to mapOf(LivePid.MassAirFlow to 4.0..8.0, LivePid.EngineLoad to 11.0..25.0, LivePid.TimingAdvance to 5.0..15.0),
        "2007 Titan 5.6" to mapOf(LivePid.MassAirFlow to 3.0..9.0, LivePid.EngineLoad to 14.0..33.0, LivePid.TimingAdvance to 10.0..20.0),
        "2007 Impreza 2.5" to mapOf(LivePid.EngineLoad to 17.6..40.5),
        "2004 Aerio 2.3" to mapOf(LivePid.MassAirFlow to 1.5..4.0, LivePid.EngineLoad to 1.5..3.5, LivePid.OxygenSensor1 to 0.05..0.95),
    )

    @Test
    fun aWarmIdleThatTheMakerCallsNormalIsNeverOutOfRange() {
        warmIdleInTheMakersOwnLists.forEach { (car, list) ->
            list.forEach { (pid, healthy) ->
                val normal = assertNotNull(pid.normalFor(idling(coolant = 88.0)), "$car $pid")
                assertTrue(healthy.start in normal && healthy.endInclusive in normal, "$car $pid is $healthy, Otto says $normal")
            }
        }
    }

    @Test
    fun aWarmGasolineIdleSaysNothingAboutAColdEngineADieselAHybridOrADrive() {
        val driving = frame(LivePid.VehicleSpeed to Reading.Read(50.0))
        listOf(LivePid.EngineSpeed, LivePid.MassAirFlow, LivePid.EngineLoad, LivePid.TimingAdvance, LivePid.WidebandSensor1).forEach { pid ->
            assertNotNull(pid.normalFor(idling(coolant = 70.0), fuel = null), "$pid")
            assertNull(pid.normalFor(idling(coolant = 69.0)), "$pid cold")
            listOf(Fuel.Diesel, Fuel.Hybrid, Fuel.PlugInHybrid).forEach { assertNull(pid.normalFor(idling(coolant = 88.0), it), "$pid $it") }
            assertNull(pid.normalFor(driving), "$pid driving")
        }
    }

    @Test
    fun aRangeThatHoldsAtEverySpeedNeedsNoIdle() {
        val neitherSpeedRead = frame(LivePid.CoolantTemperature to Reading.Read(88.0))
        assertEquals(-10.0..10.0, LivePid.LongTermFuelTrimBank1.normalFor(neitherSpeedRead))
        assertEquals(-10.0..10.0, LivePid.LongTermFuelTrimBank1.normalFor(idling(coolant = 20.0), Fuel.Diesel))
        assertNull(LivePid.EngineSpeed.normalFor(neitherSpeedRead))
    }

    @Test
    fun aHondaMayRunCoolerAndABmwHotterThanOtherCars() {
        fun coolant(make: String?) = LivePid.CoolantTemperature.frameRange(make).normalFor(idling(coolant = 88.0).values, fuel = null)
        assertEquals(80.0..105.0, coolant(null))
        assertEquals(80.0..105.0, coolant("Jeep"))
        assertEquals(76.0..105.0, coolant("Honda"))
        assertEquals(80.0..112.0, coolant("BMW"))
    }
}
