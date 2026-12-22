package app.otto.garage.playbook

import app.otto.model.CarDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThermostatTest {
    private fun cruise(seconds: Int, coolant: (Int) -> Double, speed: Double = 90.0) = Drive().also { drive ->
        repeat(seconds) { second -> drive.hold(1, rpm = 2_000.0, speed = speed, coolant = coolant(second)) }
    }.live()

    private fun finding(make: String? = null, coolant: (Int) -> Double): ThermostatFinding {
        val car = CarDetails(make, null, null, null, null)
        val result = Thermostat.result(cruise(70, coolant), MisfireCounts.NotRead, car) as LiveTestResult.Verdict
        return result.findings.single().finding as ThermostatFinding
    }

    private fun verdict(make: String? = null, coolant: (Int) -> Double): ThermostatVerdict = finding(make, coolant).verdict

    @Test
    fun aCoolantThatReachesTheHottestOpeningTemperatureOfTheMakeIsNormal() {
        assertEquals(ThermostatVerdict.Normal, verdict { 90.0 })
        assertEquals(ThermostatVerdict.Normal, verdict("Honda") { 80.0 })
        assertEquals(ThermostatVerdict.Normal, verdict("BMW") { 95.0 })
    }

    @Test
    fun aCoolantThatStaysFurtherUnderTheLowestThanCaliforniaAllowsIsAStuckOpenThermostat() {
        assertEquals(ThermostatVerdict.StaysCold, verdict { 68.0 })
        assertEquals(ThermostatVerdict.StaysCold, verdict("Honda") { 64.0 })
        assertEquals(ThermostatVerdict.StaysCold, verdict("BMW") { 77.0 })
    }

    @Test
    fun aCoolantBetweenTheTwoIsBorderline() {
        assertEquals(listOf(ThermostatVerdict.Borderline, ThermostatVerdict.Borderline), listOf(69.0, 89.0).map { verdict { _ -> it } })
        assertEquals(listOf(ThermostatVerdict.Borderline, ThermostatVerdict.Borderline), listOf(65.0, 79.0).map { verdict("Honda") { _ -> it } })
        assertEquals(listOf(ThermostatVerdict.Borderline, ThermostatVerdict.Borderline), listOf(78.0, 94.0).map { verdict("BMW") { _ -> it } })
    }

    @Test
    fun aFordTruckAtAHondasTemperatureIsNotCalledNormal() {
        assertEquals(listOf(ThermostatVerdict.Normal, ThermostatVerdict.Borderline), listOf("Honda", "Ford").map { make -> verdict(make) { 82.0 } })
    }

    @Test
    fun theFindingNamesTheMakeAndItsTemperaturesInBothUnits() {
        val acura = finding("Acura") { 60.0 }.said
        assertTrue("stays below 65 °C (149 °F)" in acura, acura)
        assertTrue("most Acura thermostats start to open at 76 to 80 °C (169 to 176 °F), depending on the engine" in acura, acura)
        assertTrue("most Toyota thermostats start to open at 80 °C (176 °F):" in finding("Toyota") { 60.0 }.said, finding("Toyota") { 60.0 }.said)
        assertTrue("most thermostats start to open at 80 to 90 °C (176 to 194 °F)" in finding { 60.0 }.said, finding { 60.0 }.said)
    }

    @Test
    fun aCoolantStillRisingMeansTheEngineIsStillWarming() {
        assertEquals(ThermostatVerdict.StillWarming, verdict { 55.0 + it * 0.1 })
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
