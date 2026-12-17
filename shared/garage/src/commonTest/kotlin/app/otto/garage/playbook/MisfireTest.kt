package app.otto.garage.playbook

import app.otto.obd.CylinderMisfires
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals

class MisfireTest {
    private fun idle(trim: Double, coolant: Double = 90.0) = Drive(coolant = coolant).hold(40, rpm = 700.0) { trims(trim) }.live()

    private fun counted(vararg thisDrive: Int, lastTen: List<Int> = thisDrive.map { 0 }) =
        MisfireCounts.Reported(thisDrive.mapIndexed { index, count -> CylinderMisfires(index + 1, count, lastTen[index]) })

    private fun finding(trim: Double, counts: MisfireCounts): Finding =
        (Misfire.result(idle(trim), counts) as LiveTestResult.Verdict).findings.single().finding

    @Test
    fun countsOnOneCylinderPointToThatCylindersPlugCoilOrInjector() {
        assertEquals(MisfireFinding.OneCylinder, finding(2.0, counted(0, 0, 41, 2)))
    }

    @Test
    fun countsOnSeveralCylindersWithLeanTrimsPointToTheLeanCause() {
        assertEquals(MisfireFinding.SeveralLean, finding(16.0, counted(20, 0, 25, 18)))
    }

    @Test
    fun countsOnSeveralCylindersWithNormalTrimsPointToWornIgnitionParts() {
        assertEquals(MisfireFinding.Several, finding(3.0, counted(20, 0, 25, 18)))
    }

    @Test
    fun noCountsThisDriveFallBackToTheLastTenDrives() {
        assertEquals(MisfireFinding.OneCylinder, finding(3.0, counted(0, 0, 0, 0, lastTen = listOf(0, 12, 0, 0))))
    }

    @Test
    fun noCountsAtAllNeverClearTheEngine() {
        assertEquals(MisfireFinding.NoneCounted, finding(3.0, counted(0, 0, 0, 0)))
    }

    @Test
    fun aCarWithoutCountsStillGetsTheTrimReading() {
        assertEquals(MisfireFinding.NotCountedLean, finding(15.0, MisfireCounts.NotReported))
        assertEquals(MisfireFinding.NotCounted, finding(2.0, MisfireCounts.NotRead))
    }

    @Test
    fun theVerdictMeasuresTheTrimAndTheCylindersThatMisfired() {
        val measured = (Misfire.result(idle(2.0), counted(0, 7)) as LiveTestResult.Verdict).findings.single().measured.map { it.name to it.value }
        assertEquals(
            listOf("total fuel trim at idle, bank 1" to 2.0, "misfires this drive, cylinder 2" to 7.0, "average misfires over the last ten drives, cylinder 2" to 0.0),
            measured,
        )
    }

    @Test
    fun aColdEngineIsNotReady() {
        assertEquals(LiveTestResult.NotWarm(40.0), Misfire.result(idle(2.0, coolant = 40.0), counted(0, 7)))
    }

    @Test
    fun aShortIdleLeavesTheIdleStep() {
        val live = Drive().hold(10, rpm = 700.0) { trims(2.0) }.live()
        assertEquals(LiveTestResult.StepsMissing(listOf(Misfire.IDLE)), Misfire.result(live, counted(0, 7)))
    }

    @Test
    fun theTestNeedsVehicleSpeedAndTheTrims() {
        val live = Drive().hold(40, rpm = 700.0) { trims(2.0) }.live(setOf(LivePid.EngineSpeed, LivePid.CoolantTemperature, LivePid.VehicleSpeed))
        assertEquals(
            LiveTestResult.CannotRun(CannotRunWhy.NotSupported(listOf(LivePid.ShortTermFuelTrimBank1, LivePid.LongTermFuelTrimBank1))),
            Misfire.result(live, counted(0, 7)),
        )
    }
}
