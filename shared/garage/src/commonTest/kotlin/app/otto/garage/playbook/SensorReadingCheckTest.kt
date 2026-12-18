package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SensorReadingCheckTest {
    private val coolantCheck = SensorReadingCheck(Sensor.CoolantTemperature)
    private val throttleCheck = SensorReadingCheck(Sensor.Throttle)

    private fun idle(sensor: Sensor, value: Double, rpm: Double = 750.0) =
        Drive(coolant = if (sensor == Sensor.CoolantTemperature) value else 40.0).hold(15, rpm) { mapOf(sensor.pid to value) }

    private fun verdict(test: LiveTest, drive: Drive): BankFinding =
        (test.result(drive.live(), MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.single()

    private fun reading(sensor: Sensor, value: Double): SensorReading = (verdict(SensorReadingCheck(sensor), idle(sensor, value)).finding as SensorFinding).reading

    private fun throttle(atIdle: Double, atRev: Double): SensorReading {
        val drive = Drive().hold(15, rpm = 750.0) { mapOf(LivePid.ThrottlePosition to atIdle) }.hold(15, rpm = 2_500.0) { mapOf(LivePid.ThrottlePosition to atRev) }
        return (verdict(throttleCheck, drive).finding as SensorFinding).reading
    }

    @Test
    fun aCoolantSensorAtTheBottomOfItsScaleIsAnOpenCircuitNotACoolEngine() {
        assertEquals(SensorReading.PinnedLow, reading(Sensor.CoolantTemperature, -40.0))
    }

    @Test
    fun aCoolantSensorAt140OrMoreIsShorted() {
        assertEquals(SensorReading.PinnedHigh, reading(Sensor.CoolantTemperature, 140.0))
    }

    @Test
    fun aColdEngineReadsInRangeBecauseTheCheckNeedsNoWarmUp() {
        assertEquals(SensorReading.InRange, reading(Sensor.CoolantTemperature, 12.0))
    }

    @Test
    fun anIntakeAirSensorPinnedAtEitherEndOfItsScaleIsACircuitFault() {
        assertEquals(SensorReading.PinnedLow, reading(Sensor.IntakeAirTemperature, -40.0))
        assertEquals(SensorReading.PinnedHigh, reading(Sensor.IntakeAirTemperature, 150.0))
        assertEquals(SensorReading.InRange, reading(Sensor.IntakeAirTemperature, 35.0))
    }

    @Test
    fun aMassAirFlowSensorReadingNoAirOrFarTooMuchAtIdleIsACircuitFault() {
        assertEquals(SensorReading.PinnedLow, reading(Sensor.MassAirFlow, 0.0))
        assertEquals(SensorReading.PinnedHigh, reading(Sensor.MassAirFlow, 271.0))
        assertEquals(SensorReading.InRange, reading(Sensor.MassAirFlow, 3.1))
    }

    @Test
    fun aThrottleReadingThatStaysFlatThroughARevIsNotRising() {
        assertEquals(SensorReading.NotRising, throttle(atIdle = 15.0, atRev = 15.3))
    }

    @Test
    fun aThrottleReadingThatRisesWithTheRevIsInRange() {
        assertEquals(SensorReading.InRange, throttle(atIdle = 15.0, atRev = 19.0))
    }

    @Test
    fun aThrottleReadingStuckAtEitherEndIsPinnedEvenThoughItAlsoDoesNotRise() {
        assertEquals(SensorReading.PinnedLow, throttle(atIdle = 0.0, atRev = 0.0))
        assertEquals(SensorReading.PinnedHigh, throttle(atIdle = 100.0, atRev = 100.0))
    }

    @Test
    fun theThrottleCheckWaitsForTheRev() {
        val drive = Drive().hold(15, rpm = 750.0) { mapOf(LivePid.ThrottlePosition to 15.0) }
        assertEquals(LiveTestResult.StepsMissing(listOf(SensorReadingCheck.REV)), throttleCheck.result(drive.live(), MisfireCounts.NotRead))
    }

    @Test
    fun aFastColdIdleCountsAsTheIdle() {
        assertEquals(SensorReading.InRange, (verdict(coolantCheck, idle(Sensor.CoolantTemperature, 5.0, rpm = 1_300.0)).finding as SensorFinding).reading)
    }

    @Test
    fun aCarWithoutTheSensorsValueCannotRunTheCheck() {
        val live = Drive().hold(15, rpm = 750.0).live()
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.NotSupported(listOf(LivePid.MassAirFlow))), SensorReadingCheck(Sensor.MassAirFlow).result(live, MisfireCounts.NotRead))
    }

    @Test
    fun theVerdictGivesTheLowestAndHighestReadingAndTheThrottleAtIdleAndAtTheHold() {
        val drive = Drive().hold(15, rpm = 750.0) { mapOf(LivePid.ThrottlePosition to 14.0) }.hold(15, rpm = 2_500.0) { mapOf(LivePid.ThrottlePosition to 20.0) }
        val expected = listOf(
            Measure("lowest throttle position", 14.0, LiveUnit.Percent),
            Measure("highest throttle position", 20.0, LiveUnit.Percent),
            Measure("throttle position at idle", 14.0, LiveUnit.Percent),
            Measure("throttle position at the rpm hold", 20.0, LiveUnit.Percent),
        )
        assertEquals(expected, verdict(throttleCheck, drive).measured)
    }

    @Test
    fun everyReadingASensorCanGiveHasWords() {
        Sensor.entries.forEach { sensor ->
            val readings = SensorReading.entries.filter { it != SensorReading.NotRising || SensorReadingCheck(sensor).steps.size > 1 }
            readings.forEach { assertTrue(SensorFinding(sensor, it).said.isNotBlank(), "$sensor $it") }
        }
    }
}
