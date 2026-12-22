package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class FixLinkTest {
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val lean = setOf(p0171, DtcCode.parse("P0174")!!)
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val o2Sensor = ServiceEntry(ServiceWork.Described.of("Replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.App)
    private val fix = Fix(FixSource.Logged(o2Sensor), RepairKind.FrontOxygenSensor)

    private fun fixed(): Garage = Garage().add(civic, "Civic")
        .diagnosed(civic, fixedOn - 3.days, lean, listOf(RepairKind.VacuumLeak, RepairKind.FrontOxygenSensor))
        .logService(civic, o2Sensor)
        .fixed(civic, p0171, fix)

    private fun Garage.state(): DiagnosisState = car(civic)!!.diagnoses.single().state

    private fun Garage.scanned(daysAfterFix: Int, vararg stored: String): Garage {
        val scan = Scan(fixedOn + daysAfterFix.days, carScan(stored = codes(*stored)))
        return (receive(scan, FilingTarget.UserPicked(civic)) as Received.Saved).garage
    }

    private fun Garage.clearedAt(daysAfterFix: Int, end: ClearEnd = ClearEnd.Cleared): Garage =
        cleared(civic, CodeClear(fixedOn + daysAfterFix.days, listOf(p0171), end, null))

    @Test
    fun aFixForOneOfItsCodesLinksTheOpenDiagnosisAndClosesIt() {
        val garage = fixed()
        assertEquals(DiagnosisState.Fixed(fix), garage.state())
        assertEquals(emptyList(), garage.car(civic)!!.openCodedDiagnoses)
    }

    @Test
    fun aFixForACodeWithNoOpenDiagnosisChangesNothing() {
        val garage = Garage().add(civic, "Civic").diagnosed(civic, fixedOn, lean, listOf(RepairKind.VacuumLeak))
        assertEquals(garage, garage.fixed(civic, DtcCode.parse("P0420")!!, fix))
    }

    @Test
    fun aCleanScanTwoWeeksAfterTheFixConfirmsIt() {
        val early = fixed().scanned(daysAfterFix = 13)
        assertEquals(DiagnosisState.Fixed(fix), early.state())
        assertEquals(DiagnosisState.Confirmed(fix, fixedOn + 14.days, FixProof.Scan), early.scanned(daysAfterFix = 14).state())
    }

    @Test
    fun aRefreshThatFindsNothingNewStillConfirms() {
        val garage = fixed().scanned(daysAfterFix = 2)
        val refreshed = garage.refresh(Scan(fixedOn + 15.days, carScan()), onAdapter = civic)
        assertEquals(DiagnosisState.Confirmed(fix, fixedOn + 15.days, FixProof.Scan), refreshed.state())
    }

    @Test
    fun theCodeBackAfterAClearFailsTheFix() {
        val garage = fixed().clearedAt(daysAfterFix = 1).scanned(daysAfterFix = 6, "P0171")
        assertEquals(DiagnosisState.Failed(fix, fixedOn + 6.days, setOf(p0171), FixProof.Scan), garage.state())
    }

    @Test
    fun theCodeBackAfterACleanScanFailsTheFixEvenAfterTwoWeeks() {
        val garage = fixed().scanned(daysAfterFix = 3).scanned(daysAfterFix = 20, "P0174")
        assertEquals(DiagnosisState.Failed(fix, fixedOn + 20.days, setOf(DtcCode.parse("P0174")!!), FixProof.Scan), garage.state())
    }

    @Test
    fun aCodeLeftStoredFromBeforeTheFixIsNotACodeComingBack() {
        assertEquals(DiagnosisState.Fixed(fix), fixed().scanned(daysAfterFix = 30, "P0171").state())
    }

    @Test
    fun aClearThatDidNotTakeTheCodeAwayDoesNotFailTheFix() {
        for (end in listOf(ClearEnd.CameBack(listOf(p0171)), ClearEnd.Unconfirmed)) {
            val garage = fixed().clearedAt(daysAfterFix = 1, end).scanned(daysAfterFix = 6, "P0171")
            assertEquals(DiagnosisState.Fixed(fix), garage.state(), "$end")
        }
    }

    @Test
    fun aClearAloneDoesNotConfirmAndTheTwoWeeksCountFromIt() {
        val cleared = fixed().clearedAt(daysAfterFix = 20).scanned(daysAfterFix = 21)
        assertEquals(DiagnosisState.Fixed(fix), cleared.state())
        assertEquals(DiagnosisState.Confirmed(fix, fixedOn + 34.days, FixProof.Scan), cleared.scanned(daysAfterFix = 34).state())
    }

    @Test
    fun anEditedFixEntryStaysLinked() {
        val edited = o2Sensor.copy(work = ServiceWork.Described.of("Replaced the upstream O2 sensor")!!)
        assertEquals(DiagnosisState.Fixed(fix.copy(source = FixSource.Logged(edited))), fixed().editService(civic, 0, o2Sensor, edited).state())
    }

    @Test
    fun deletingTheFixEntryReopensTheDiagnosis() {
        val garage = fixed().scanned(daysAfterFix = 14).deleteService(civic, 0, o2Sensor)
        assertEquals(DiagnosisState.Open, garage.state())
        assertEquals(emptyList(), garage.car(civic)!!.maintenance.entries)
    }

    @Test
    fun deletingAnotherEntryKeepsTheLink() {
        val other = o2Sensor.copy(work = ServiceWork.Described.of("New wipers")!!)
        val garage = fixed().logService(civic, other).deleteService(civic, 1, other)
        assertEquals(DiagnosisState.Fixed(fix), garage.state())
    }

    @Test
    fun eachStateComesBackAfterARestart() = runTest {
        val file = MemoryFile()
        val failed = fixed().clearedAt(1).scanned(5, "P0171")
        val garage = failed.diagnosed(civic, fixedOn + 6.days, setOf(DtcCode.parse("P0302")!!), listOf(RepairKind.IgnitionCoil))
            .logService(civic, o2Sensor.copy(work = ServiceWork.Described.of("New coil")!!))
        val linked = garage.fixed(civic, DtcCode.parse("P0302")!!, Fix(FixSource.Logged(garage.car(civic)!!.maintenance.entries.last()), RepairKind.IgnitionCoil))
        GarageStore(file, KeptCopies()).save(linked)
        assertEquals(LoadedGarage(linked, problems = emptyList()), GarageStore(file, KeptCopies()).load())
        assertEquals(listOf(DiagnosisState.Failed::class, DiagnosisState.Fixed::class), linked.car(civic)!!.diagnoses.map { it.state::class })
    }

    @Test
    fun aDiagnosisSavedBeforeFixLinksLoadsAsOpen() = runTest {
        val file = MemoryFile()
        file.text = """{"cars":[{"id":"civic","name":"Civic","diagnoses":[{"call":1,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Open"}]}]}"""
        val load = GarageStore(file, KeptCopies()).load()
        assertEquals(emptyList(), load.problems)
        assertEquals(DiagnosisState.Open, load.garage.state())
    }

    @Test
    fun aFixedStateWithoutItsEntryIsAProblem() = runTest {
        val file = MemoryFile()
        val diagnoses = """[{"call":1,"codes":["P0171"],"kinds":["vacuum_leak"],"state":"Fixed","fixKind":"vacuum_leak"}]"""
        file.text = """{"cars":[{"id":"civic","name":"Civic","diagnoses":$diagnoses}]}"""
        assertEquals(listOf(GarageProblem.DetailsNotRead("Civic", diagnoses)), GarageStore(file, KeptCopies()).load().problems)
    }
}
