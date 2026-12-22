package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class OttosTakeTest {
    private val now = Instant.parse("2026-12-18T00:00:00Z")
    private val p0171 = code("P0171")
    private val p0300 = code("P0300")
    private val p0420 = code("P0420")
    private val p0442 = code("P0442")
    private val oilLongAgo = service(ServiceItem.OilChange, LocalDate(2026, 5, 1))
    private val tiresLately = service(ServiceItem.TireRotation, LocalDate(2026, 7, 1))
    private val brakesLately = service(ServiceItem.BrakePads, LocalDate(2026, 11, 1))
    private val vacuumFix = Fix(FixSource.Logged(service(ServiceItem.OilChange, LocalDate(2026, 12, 1))), RepairKind.VacuumLeak)

    private fun code(text: String): DtcCode = checkNotNull(DtcCode.parse(text))

    private fun service(item: ServiceItem, day: LocalDate) = ServiceEntry(ServiceWork.Listed(item), DoneWhen.On(day), null, EntrySource.App)

    private fun scanned(vararg stored: String): Scan = Scan(now - 1.days, carScan(stored = codes(*stored)))

    private fun car(scan: Scan? = null, diagnoses: List<Diagnosis> = emptyList(), services: List<ServiceEntry> = emptyList()) =
        SavedCar(CarId("civic"), "Civic", null, listOfNotNull(scan), maintenance = MaintenanceLog(services), diagnoses = diagnoses)

    private fun diagnosis(code: DtcCode, kinds: List<RepairKind> = listOf(RepairKind.VacuumLeak, RepairKind.MafSensor), state: DiagnosisState = DiagnosisState.Open) =
        Diagnosis(now - 20.days, null, setOf(code), kinds, state)

    private fun steps(take: OttosTake): List<TakeStep> = (take as OttosTake.Steps).steps

    @Test
    fun aCarNeverScannedWithNoServiceAsksForAScan() {
        assertEquals(OttosTake.NeedsScan, car().ottosTake(now, openIssues = emptyList()))
    }

    @Test
    fun aCleanScanWithNothingDueSaysNothingNeedsTheUser() {
        assertEquals(OttosTake.AllClear, car(scanned()).ottosTake(now, openIssues = emptyList()))
    }

    @Test
    fun aCleanScanWhileTheCarIsStillCheckingItselfAsksForAnotherScan() {
        val notReady = readiness(false, *Monitor.entries.take(4).map { it to MonitorState.Incomplete }.toTypedArray())
        assertEquals(OttosTake.StillChecking, car(Scan(now - 1.days, carScan(readiness = notReady))).ottosTake(now, openIssues = emptyList()))
    }

    @Test
    fun aScanThatCouldNotReadTheCodesIsNotAllClear() {
        val unread = Scan(now - 1.days, CarScan(Reading.NotRead.NoData, Reading.NotRead.NoData, codes(), codes(), readiness(), null))
        assertEquals(OttosTake.NeedsScan, car(unread).ottosTake(now, openIssues = emptyList()))
    }

    @Test
    fun aCodeBackAfterAFixComesFirstThenTheFixToTryThenOverdueServiceAndTheRestIsCut() {
        val take = car(
            scanned("P0171", "P0300", "P0420"),
            diagnoses = listOf(
                diagnosis(p0300, kinds = listOf(RepairKind.SparkPlugs, RepairKind.IgnitionCoil)),
                diagnosis(p0171, state = DiagnosisState.Failed(vacuumFix, now - 1.days, setOf(p0171), FixProof.Scan)),
                diagnosis(p0442, state = DiagnosisState.Fixed(vacuumFix)),
            ),
            services = listOf(oilLongAgo, tiresLately),
        ).ottosTake(now, openIssues = listOf("A squeak from the front left wheel"))
        assertEquals(
            listOf(
                TakeStep.CodeCameBack(listOf(p0171), RepairKind.VacuumLeak),
                TakeStep.FixFirst(listOf(p0300), RepairKind.SparkPlugs, RepairKind.IgnitionCoil),
                TakeStep.ServiceOverdue(ServiceDue.Overdue(ServiceItem.OilChange, null, daysOver = 48)),
            ),
            steps(take),
        )
    }

    @Test
    fun belowTheUrgentStepsComeAnUnexplainedCodeThenAFixToConfirmThenWhatOttoRemembersThenTheNextService() {
        val worked = DriverAnswer(RepairWorked.Yes, now - 2.days, AnsweredBy.Voice)
        val car = car(scanned("P0420"), diagnoses = listOf(diagnosis(p0442, state = DiagnosisState.Fixed(vacuumFix, worked))), services = listOf(brakesLately))
        assertEquals(
            listOf(TakeStep.UnexplainedCode(listOf(p0420)), TakeStep.ConfirmFix(listOf(p0442), RepairKind.VacuumLeak), TakeStep.OpenIssue("A squeak from the front left wheel")),
            steps(car.ottosTake(now, openIssues = listOf("A squeak from the front left wheel"))),
        )
        assertEquals(
            listOf(TakeStep.OpenIssue("A squeak from the front left wheel"), TakeStep.ServiceSoon(car.serviceDue(now).first { it.item == ServiceItem.BrakePads })),
            steps(car.copy(scans = listOf(scanned()), diagnoses = emptyList()).ottosTake(now, openIssues = listOf("A squeak from the front left wheel"))),
        )
    }

    @Test
    fun theNextServiceIsTheMostUrgentOneNotYetOverdue() {
        val take = car(scanned(), services = listOf(brakesLately, tiresLately)).ottosTake(now, openIssues = emptyList())
        assertEquals(listOf(TakeStep.ServiceSoon(ServiceDue.DueSoon(ServiceItem.TireRotation, null, daysLeft = 12))), steps(take))
    }

    @Test
    fun aFixToTryOnlyShowsWhileItsCodeIsStillOn() {
        assertEquals(OttosTake.AllClear, car(scanned(), diagnoses = listOf(diagnosis(p0300))).ottosTake(now, openIssues = emptyList()))
    }

    @Test
    fun aDiagnosisWithNoNamedFixLeavesItsCodeUnexplained() {
        val take = car(scanned("P0300"), diagnoses = listOf(diagnosis(p0300, kinds = listOf(RepairKind.Other)))).ottosTake(now, openIssues = emptyList())
        assertEquals(listOf(TakeStep.UnexplainedCode(listOf(p0300))), steps(take))
    }

    @Test
    fun aNewerDiagnosisOfTheSameCodeReplacesTheOlderOne() {
        val failed = diagnosis(p0171, state = DiagnosisState.Failed(vacuumFix, now - 5.days, setOf(p0171), FixProof.Scan))
        val take = car(scanned("P0171"), diagnoses = listOf(failed, diagnosis(p0171, kinds = listOf(RepairKind.FuelPressure)))).ottosTake(now, openIssues = emptyList())
        assertEquals(listOf(TakeStep.FixFirst(listOf(p0171), RepairKind.FuelPressure, then = null)), steps(take))
    }

    @Test
    fun aCodeBackAfterAConfirmedFixIsUnexplainedAgain() {
        val confirmed = diagnosis(p0171, state = DiagnosisState.Confirmed(vacuumFix, now - 5.days, FixProof.Scan))
        assertEquals(listOf(TakeStep.UnexplainedCode(listOf(p0171))), steps(car(scanned("P0171"), diagnoses = listOf(confirmed)).ottosTake(now, openIssues = emptyList())))
    }

    @Test
    fun aFixLoggedAsSomethingElseIsNotNamed() {
        val other = Fix(vacuumFix.source, RepairKind.Other)
        val take = car(scanned("P0171"), diagnoses = listOf(diagnosis(p0171, state = DiagnosisState.Failed(other, now - 1.days, setOf(p0171), FixProof.Scan)))).ottosTake(now, openIssues = emptyList())
        assertEquals(listOf(TakeStep.CodeCameBack(listOf(p0171), fix = null)), steps(take))
    }

    @Test
    fun aProblemWithNoCodeAddsNoStepAndHidesNoCode() {
        val leak = Diagnosis(now - 2.days, null, emptySet(), listOf(RepairKind.OilPanGasket), DiagnosisState.Open, Symptom.Leak)
        val fixedLeak = leak.copy(state = DiagnosisState.Fixed(Fix(FixSource.Told(now - 1.days), RepairKind.OilPanGasket)))
        assertEquals(OttosTake.AllClear, car(scanned(), diagnoses = listOf(leak, fixedLeak)).ottosTake(now, openIssues = emptyList()))
        val withCode = car(scanned("P0300"), diagnoses = listOf(diagnosis(p0300), leak)).ottosTake(now, openIssues = emptyList())
        assertEquals(listOf(TakeStep.FixFirst(listOf(p0300), RepairKind.VacuumLeak, RepairKind.MafSensor)), steps(withCode))
    }
}
