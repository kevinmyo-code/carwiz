package app.otto.garage

import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.model.Units
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class FixPickerTest {
    private val today = LocalDate(2027, 1, 10)
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val p0174 = DtcCode.parse("P0174")!!
    private val ranked = listOf(RepairKind.VacuumLeak, RepairKind.MafSensor, RepairKind.FrontOxygenSensor)

    private fun diagnosed(): Garage = Garage().add(civic, "Civic").diagnosed(civic, at(1_800_000_000), setOf(p0174, p0171), ranked)

    private fun form(fix: FixPick?) = LogbookForm(today, LogbookWork.Written("Replaced the front O2 sensor"), "", "", "", "", fix)

    @Test
    fun aCarWithNoOpenDiagnosisOffersNoProblemToPick() {
        assertEquals(emptyList(), Garage().add(civic, "Civic").car(civic)!!.fixProblems())
    }

    @Test
    fun anOpenDiagnosisOffersItsCodesWithItsRankedKindsFirstThenSomethingElse() {
        assertEquals(listOf(FixProblem(listOf(p0171, p0174), ranked + RepairKind.Other)), diagnosed().car(civic)!!.fixProblems())
    }

    @Test
    fun aProblemShowsItsCodesAndEachRepairShowsItsWords() {
        val problem = diagnosed().car(civic)!!.fixProblems().single()
        assertEquals("P0171, P0174", problem.shown)
        assertEquals(listOf("Vacuum leak", "MAF sensor", "Front oxygen sensor", "Something else"), problem.kinds.map { it.shown })
    }

    @Test
    fun aLinkedDiagnosisIsNoLongerOffered() {
        val ready = form(FixPick(p0174, RepairKind.FrontOxygenSensor)).read(today, Units.UsCustomary) as LogbookFormRead.Ready
        assertEquals(emptyList(), diagnosed().logService(civic, ready.entry, ready.fix).car(civic)!!.fixProblems())
    }

    @Test
    fun aPickedProblemSavesTheLinkWithTheEntry() {
        val ready = form(FixPick(p0171, RepairKind.FrontOxygenSensor)).read(today, Units.UsCustomary) as LogbookFormRead.Ready
        val state = diagnosed().logService(civic, ready.entry, ready.fix).car(civic)!!.diagnoses.single().state
        assertEquals(DiagnosisState.Fixed(Fix(FixSource.Logged(ready.entry), RepairKind.FrontOxygenSensor)), state)
    }

    @Test
    fun aPickedProblemWithNoRepairPickedIsNotReady() {
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Fix)), form(FixPick(p0171, kind = null)).read(today, Units.UsCustomary))
    }

    @Test
    fun noProblemPickedSavesTheEntryAlone() {
        val ready = form(fix = null).read(today, Units.UsCustomary) as LogbookFormRead.Ready
        assertEquals(DiagnosisState.Open, diagnosed().logService(civic, ready.entry, ready.fix).car(civic)!!.diagnoses.single().state)
    }
}
