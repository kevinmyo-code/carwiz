package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.obd.CarScan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class HealthRepairsTest {
    private val leak = carScan(stored = codes("P0456"))
    private val worked = DiagnosisState.Confirmed(logged("2026-11-21"), noon("2026-12-08"), FixProof.Scan)

    private fun repaired(state: DiagnosisState, vararg scans: Scan) =
        healthCar(scanOn("2026-11-10", leak), scanOn("2026-11-22"), *scans, diagnoses = listOf(diagnosis(state, "P0456"))).timeline()

    private fun verdictOf(state: DiagnosisState): FixVerdict = repaired(state).repairs.single().verdict

    @Test
    fun eachResultKeepsWhoProvedIt() {
        val fix = logged("2026-11-21")
        val cases = listOf(
            worked to FixVerdict.StayedAway(listOf(dtc("P0456"))),
            DiagnosisState.Fixed(fix, said(RepairWorked.Yes, "2026-11-25")) to FixVerdict.DriverSaysWorked,
            DiagnosisState.Failed(fix, noon("2026-12-01"), setOf(dtc("P0456")), FixProof.Scan) to FixVerdict.CameBack(listOf(dtc("P0456")), noon("2026-12-01")),
            DiagnosisState.Failed(fix, noon("2026-12-01"), emptySet(), FixProof.Driver, said(RepairWorked.No, "2026-12-01")) to FixVerdict.DriverSaysFailed,
            DiagnosisState.Fixed(fix) to FixVerdict.TooSoon(scansCheckIt = true),
            DiagnosisState.Fixed(fix, said(RepairWorked.NotSure, "2026-11-25")) to FixVerdict.TooSoon(scansCheckIt = true),
        )
        assertEquals(cases.map { it.second }, cases.map { verdictOf(it.first) })
    }

    @Test
    fun aRepairWithNoCodeIsNotCheckedByScans() {
        val rattle = Diagnosis(noon("2026-11-01"), null, emptySet(), listOf(RepairKind.HeatShield), DiagnosisState.Fixed(told("2026-11-21")), Symptom.Leak)
        val repair = healthCar(scanOn("2026-11-10"), diagnoses = listOf(rattle)).timeline().repairs.single()
        assertEquals(FixVerdict.TooSoon(scansCheckIt = false), repair.verdict)
        assertEquals(RepairName.Kind(RepairKind.MafSensor), repair.name)
    }

    @Test
    fun aProvedRepairMarksItsLaneFixed() {
        val lane = repaired(worked).lane("P0456")
        assertEquals(LaneEnd.Fixed(DoneWhen.On(LocalDate(2026, 11, 21))), lane.end)
        assertEquals(listOf(DoneWhen.On(LocalDate(2026, 11, 21))), lane.repairs.map { it.done })
        assertEquals(LaneEnd.LastSeen(noon("2026-11-10")), repaired(DiagnosisState.Fixed(logged("2026-11-21"), said(RepairWorked.Yes, "2026-11-25"))).lane("P0456").end)
    }

    @Test
    fun aCodeBackAfterAProvedRepairIsNotFixed() {
        val back = repaired(worked, scanOn("2026-12-08"), scanOn("2026-12-18", leak), scanOn("2026-12-20"))
        assertEquals(LaneEnd.LastSeen(noon("2026-12-18")), back.lane("P0456").end)
        assertEquals(FixVerdict.CameBackLater(listOf(dtc("P0456")), noon("2026-12-18")), back.repairs.single().verdict)
    }

    @Test
    fun aPermanentCodeThatOutlastsTheProofStillEndsFixed() {
        val permanent: CarScan = carScan(permanent = codes("P0456"))
        val gone = repaired(worked, scanOn("2026-12-08", permanent), scanOn("2026-12-10", permanent), scanOn("2026-12-20"))
        assertEquals(LaneEnd.Fixed(DoneWhen.On(LocalDate(2026, 11, 21))), gone.lane("P0456").end)
        assertEquals(LaneEnd.OnNow, repaired(worked, scanOn("2026-12-10", permanent)).lane("P0456").end)
    }

    @Test
    fun repairsAreNewestFirstAndOnlyThoseInTheWindow() {
        val states = listOf(logged("2026-03-01", "Old hose"), logged("2026-09-05", "Intake hose replaced"), told("2026-11-21")).map(DiagnosisState::Fixed)
        val car = healthCar(scanOn("2026-02-01"), scanOn("2026-12-20"), diagnoses = states.map { diagnosis(it, "P0456") } + diagnosis(DiagnosisState.Open, "P0171"))
        val names = car.timeline().repairs.map { it.name }
        assertEquals(listOf(RepairName.Kind(RepairKind.MafSensor), RepairName.Logged(ServiceWork.Described.of("Intake hose replaced")!!)), names)
    }

    @Test
    fun aLoggedDayStaysThatDayWestOfGreenwich() {
        val car = healthCar(scanOn("2026-11-10", leak), diagnoses = listOf(diagnosis(worked, "P0456")))
        val timeline = car.timeline(TimeZone.of("America/Los_Angeles"))
        assertEquals(DoneWhen.On(LocalDate(2026, 11, 21)), timeline.repairs.single().done)
        assertEquals(DoneWhen.On(LocalDate(2026, 11, 21)), timeline.lane("P0456").repairs.single().done)
    }
}
