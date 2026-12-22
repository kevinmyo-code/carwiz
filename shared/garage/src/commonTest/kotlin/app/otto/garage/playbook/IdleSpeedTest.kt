package app.otto.garage.playbook

import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals

class IdleSpeedTest {
    private fun idle(rpm: Double, trim: Double, coolant: Double = 90.0) = Drive(coolant = coolant).hold(30, rpm = rpm) { trims(trim) }.live()

    private fun finding(rpm: Double, trim: Double): Finding = (IdleSpeed.result(idle(rpm, trim), MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.single().finding

    @Test
    fun aHighIdleWithLeanTrimsPointsToAVacuumLeak() {
        assertEquals(IdleSpeedFinding.HighAndLean, finding(1_400.0, 16.0))
    }

    @Test
    fun aHighIdleWithNormalTrimsPointsToTheThrottleOrItsLoads() {
        assertEquals(IdleSpeedFinding.High, finding(1_400.0, 2.0))
    }

    @Test
    fun aLowIdleIsLow() {
        assertEquals(IdleSpeedFinding.Low, finding(450.0, 2.0))
    }

    @Test
    fun aTypicalIdleWithLeanTrimsStillPointsToAVacuumLeak() {
        assertEquals(IdleSpeedFinding.TypicalButLean, finding(750.0, 16.0))
    }

    @Test
    fun aTypicalIdleWithNormalTrimsDoesNotClearTheCode() {
        assertEquals(IdleSpeedFinding.Typical, finding(750.0, 2.0))
    }

    @Test
    fun theBandEdgesCountAsTypicalSoAHealthyV8At500RpmIsNotCalledLow() {
        assertEquals(IdleSpeedFinding.Typical, finding(500.0, 2.0))
        assertEquals(IdleSpeedFinding.Typical, finding(1_100.0, 2.0))
    }

    @Test
    fun theVerdictMeasuresTheIdleSpeedAndTheTrim() {
        val measured = (IdleSpeed.result(idle(1_400.0, 16.0), MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.single().measured.map { it.name to it.value }
        assertEquals(listOf("average warm idle speed" to 1_400.0, "total fuel trim at idle, bank 1" to 16.0), measured)
    }

    @Test
    fun aColdEngineIsNotReady() {
        assertEquals(LiveTestResult.NotWarm(40.0), IdleSpeed.result(idle(1_400.0, 2.0, coolant = 40.0), MisfireCounts.NotRead))
    }

    @Test
    fun aShortIdleLeavesTheIdleStep() {
        val live = Drive().hold(10, rpm = 750.0) { trims(2.0) }.live()
        assertEquals(LiveTestResult.StepsMissing(listOf(IdleSpeed.IDLE)), IdleSpeed.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun aRevAboveTheIdleCeilingIsNotAnIdle() {
        val live = Drive().hold(30, rpm = 2_500.0) { trims(2.0) }.live()
        assertEquals(LiveTestResult.StepsMissing(listOf(IdleSpeed.IDLE)), IdleSpeed.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun theTestNeedsTheTrims() {
        val live = Drive().hold(30, rpm = 750.0).live(setOf(LivePid.EngineSpeed, LivePid.CoolantTemperature, LivePid.VehicleSpeed))
        assertEquals(
            LiveTestResult.CannotRun(CannotRunWhy.NotSupported(listOf(LivePid.ShortTermFuelTrimBank1, LivePid.LongTermFuelTrimBank1))),
            IdleSpeed.result(live, MisfireCounts.NotRead),
        )
    }
}
