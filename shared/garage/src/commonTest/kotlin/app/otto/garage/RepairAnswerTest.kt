package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class RepairAnswerTest {
    private val civic = CarId("civic")
    private val p0302 = DtcCode.parse("P0302")!!
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val diagnosedOn = fixedOn - 3.days
    private val callAfter = fixedOn + 4.days
    private val newCoil = ServiceEntry(ServiceWork.Described.of("New coil")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.App)
    private val coil = Fix(FixSource.Logged(newCoil), RepairKind.IgnitionCoil)
    private val toldGasket = Fix(FixSource.Told(callAfter), RepairKind.OilPanGasket)

    private fun said(worked: RepairWorked, at: Instant = callAfter) = DriverAnswer(worked, at, AnsweredBy.Voice)

    private fun misfire(): Garage = Garage().add(civic, "Civic").diagnosed(civic, diagnosedOn, setOf(p0302), listOf(RepairKind.IgnitionCoil, RepairKind.SparkPlugs))

    private fun coilFixed(): Garage = misfire().logService(civic, newCoil).fixed(civic, p0302, coil)

    private fun leak(): Garage = Garage().add(civic, "Civic").diagnosed(civic, diagnosedOn, emptySet(), listOf(RepairKind.OilPanGasket), Symptom.Leak)

    private fun Garage.answered(worked: RepairWorked, kind: RepairKind = RepairKind.IgnitionCoil, at: Instant = callAfter) = repairAnswered(civic, diagnosedOn, kind, said(worked, at))

    private fun Garage.scannedOn(at: Instant, vararg stored: String): Garage =
        (receive(Scan(at, carScan(stored = codes(*stored))), FilingTarget.UserPicked(civic)) as Received.Saved).garage

    private fun Garage.state(): DiagnosisState = car(civic)!!.diagnoses.single().state

    private fun Garage.asksAbout(now: Instant): RepairKind? = (car(civic)!!.repairToAsk(now)?.state as? DiagnosisState.Linked)?.fix?.kind

    @Test
    fun aRepairThatDidNotWorkFailsByTheDriversWordWithOrWithoutACode() {
        assertEquals(DiagnosisState.Failed(coil, callAfter, emptySet(), FixProof.Driver, said(RepairWorked.No)), coilFixed().answered(RepairWorked.No).state())
        assertEquals(DiagnosisState.Failed(toldGasket, callAfter, emptySet(), FixProof.Driver, said(RepairWorked.No)), leak().answered(RepairWorked.No, RepairKind.OilPanGasket).state())
    }

    @Test
    fun aRepairThatWorkedIsProvedByTheDriverOnlyWhenThereIsNoCodeToScanFor() {
        assertEquals(DiagnosisState.Confirmed(toldGasket, callAfter, FixProof.Driver, said(RepairWorked.Yes)), leak().answered(RepairWorked.Yes, RepairKind.OilPanGasket).state())
        val worked = coilFixed().answered(RepairWorked.Yes)
        assertEquals(DiagnosisState.Fixed(coil, said(RepairWorked.Yes)), worked.state())
        assertEquals(DiagnosisState.Confirmed(coil, fixedOn + 15.days, FixProof.Scan, said(RepairWorked.Yes)), worked.scannedOn(fixedOn + 15.days).state())
        val cameBack = worked.scannedOn(fixedOn + 5.days).scannedOn(fixedOn + 6.days, "P0302")
        assertEquals(DiagnosisState.Failed(coil, fixedOn + 6.days, setOf(p0302), FixProof.Scan, said(RepairWorked.Yes)), cameBack.state())
    }

    @Test
    fun aDriverWhoIsNotSureOnlyMovesWhenOttoAsksNext() {
        val notSure = coilFixed().answered(RepairWorked.NotSure)
        assertEquals(DiagnosisState.Fixed(coil, said(RepairWorked.NotSure)), notSure.state())
        assertEquals(null, notSure.asksAbout(callAfter + 6.days))
        assertEquals(RepairKind.IgnitionCoil, notSure.asksAbout(callAfter + 7.days))
    }

    @Test
    fun aRepairToldButNeverLoggedClosesTheOpenCaseFromTheCallOn() {
        val told = Fix(FixSource.Told(callAfter), RepairKind.SparkPlugs)
        val answered = misfire().answered(RepairWorked.Yes, RepairKind.SparkPlugs)
        assertEquals(DiagnosisState.Fixed(told, said(RepairWorked.Yes)), answered.state())
        assertEquals(DiagnosisState.Fixed(told, said(RepairWorked.Yes)), answered.scannedOn(callAfter + 13.days).state())
        assertEquals(DiagnosisState.Confirmed(told, callAfter + 14.days, FixProof.Scan, said(RepairWorked.Yes)), answered.scannedOn(callAfter + 14.days).state())
    }

    @Test
    fun aLogEntryChangeLeavesAToldRepairAlone() {
        val told = misfire().logService(civic, newCoil).answered(RepairWorked.NotSure)
        assertEquals(told.state(), told.deleteService(civic, 0, newCoil).state())
    }

    @Test
    fun anotherRepairThatWorkedReplacesTheOneOnTheCase() {
        val plugs = Fix(FixSource.Told(callAfter), RepairKind.SparkPlugs)
        assertEquals(DiagnosisState.Fixed(plugs, said(RepairWorked.Yes)), coilFixed().answered(RepairWorked.Yes, RepairKind.SparkPlugs).state())
    }

    @Test
    fun anotherRepairThatDidNotWorkOrASettledCaseChangesNothing() {
        assertEquals(coilFixed(), coilFixed().answered(RepairWorked.No, RepairKind.SparkPlugs))
        val failed = coilFixed().answered(RepairWorked.No)
        assertEquals(failed, failed.answered(RepairWorked.Yes))
    }

    @Test
    fun aScanNeverSettlesAProblemWithNoCode() {
        val waiting = leak().answered(RepairWorked.NotSure, RepairKind.OilPanGasket)
        assertEquals(waiting.state(), waiting.scannedOn(callAfter + 20.days).scannedOn(callAfter + 40.days, "P0302").state())
    }

    @Test
    fun ottoAsksOnceTheRepairIsHalfADayOldAndStopsAfterSixtyDays() {
        val asks = listOf(11.hours, 12.hours, 60.days, 61.days).map { coilFixed().asksAbout(fixedOn + it) }
        assertEquals(listOf(null, RepairKind.IgnitionCoil, RepairKind.IgnitionCoil, null), asks)
        assertEquals(null, misfire().asksAbout(callAfter))
        assertEquals(null, coilFixed().answered(RepairWorked.Yes).asksAbout(fixedOn + 30.days))
    }

    @Test
    fun ottoAsksAboutOneRepairAtMostTwice() {
        val once = coilFixed().repairAsked(civic, diagnosedOn, fixedOn + 2.days).repairAsked(civic, diagnosedOn, fixedOn + 2.days)
        assertEquals(RepairKind.IgnitionCoil, once.asksAbout(fixedOn + 10.days))
        assertEquals(null, once.repairAsked(civic, diagnosedOn, fixedOn + 10.days).asksAbout(fixedOn + 30.days))
    }

    @Test
    fun aRepairAskedAboutLatelyGivesWayToTheNextNewest() {
        val both = coilFixed().diagnosed(civic, fixedOn + 1.days, emptySet(), listOf(RepairKind.OilPanGasket), Symptom.Leak)
            .repairAnswered(civic, fixedOn + 1.days, RepairKind.OilPanGasket, said(RepairWorked.NotSure, fixedOn + 2.days))
        assertEquals(RepairKind.IgnitionCoil, both.asksAbout(fixedOn + 4.days))
        assertEquals(RepairKind.OilPanGasket, both.asksAbout(fixedOn + 9.days))
        assertEquals(null, both.repairAsked(civic, diagnosedOn, fixedOn + 4.days).asksAbout(fixedOn + 5.days))
    }

    @Test
    fun onlyAnOpenCaseWithACodeIsLinkedByCode() {
        val both = misfire().diagnosed(civic, fixedOn, emptySet(), listOf(RepairKind.OilPanGasket), Symptom.Leak).car(civic)!!
        assertEquals(listOf(setOf(p0302)), both.openCodedDiagnoses.map { it.codes })
        assertEquals(listOf("P0302"), both.fixProblems().map { it.shown })
    }

    @Test
    fun aNewDiagnosisReplacesTheOpenOneForTheSameSymptom() {
        val again = leak().diagnosed(civic, callAfter, emptySet(), listOf(RepairKind.RearMainSeal), Symptom.Leak)
        assertEquals(listOf(listOf(RepairKind.RearMainSeal)), again.car(civic)!!.diagnoses.map { it.kinds })
        assertEquals(2, leak().diagnosed(civic, callAfter, emptySet(), listOf(RepairKind.WheelBearing), Symptom.Noise).car(civic)!!.diagnoses.size)
    }

    @Test
    fun aDiagnosisIsAboutCodesOrASymptomNeverBothOrNeither() {
        assertFailsWith<IllegalArgumentException> { misfire().diagnosed(civic, callAfter, setOf(p0302), listOf(RepairKind.SparkPlugs), Symptom.Noise) }
        assertFailsWith<IllegalArgumentException> { misfire().diagnosed(civic, callAfter, emptySet(), listOf(RepairKind.SparkPlugs)) }
    }

    @Test
    fun eachAnswerComesBackAfterARestart() = runTest {
        val cases = RepairWorked.entries.flatMap { listOf(coilFixed().answered(it), leak().answered(it, RepairKind.OilPanGasket)) } + leak()
        cases.forEach { garage ->
            val file = MemoryFile()
            GarageStore(file, KeptCopies()).save(garage)
            assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())
        }
    }
}
