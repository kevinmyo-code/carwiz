package app.otto.garage.playbook

import kotlin.test.Test
import kotlin.test.assertEquals

class ThermostatTest {
    private fun cruise(seconds: Int, coolant: (Int) -> Double, speed: Double = 90.0) = Drive().also { drive ->
        repeat(seconds) { second -> drive.hold(1, rpm = 2_000.0, speed = speed, coolant = coolant(second)) }
    }.live()

    private fun finding(seconds: Int = 70, coolant: (Int) -> Double): Finding =
        (Thermostat.result(cruise(seconds, coolant), MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.single().finding

    @Test
    fun aCoolantThatStaysBelow71OnACruiseIsAStuckOpenThermostat() {
        assertEquals(ThermostatFinding.StaysCold, finding { 63.0 })
    }

    @Test
    fun aCoolantAt85OrMoreIsNormal() {
        assertEquals(ThermostatFinding.Normal, finding { 92.0 })
    }

    @Test
    fun aCoolantBetweenIsBorderline() {
        assertEquals(ThermostatFinding.Borderline, finding { 78.0 })
    }

    @Test
    fun aCoolantStillRisingMeansTheEngineIsStillWarming() {
        assertEquals(ThermostatFinding.StillWarming, finding { 55.0 + it * 0.1 })
    }

    @Test
    fun theTestRunsOnAColdEngineButNeedsADriveNotAParkedRev() {
        val parked = Thermostat.result(cruise(70, { 60.0 }, speed = 0.0), MisfireCounts.NotRead)
        assertEquals(LiveTestResult.StepsMissing(listOf(Thermostat.CRUISE)), parked)
    }

    @Test
    fun slowTrafficDoesNotCountAsTheCruise() {
        assertEquals(LiveTestResult.StepsMissing(listOf(Thermostat.CRUISE)), Thermostat.result(cruise(70, { 60.0 }, speed = 30.0), MisfireCounts.NotRead))
    }
}
