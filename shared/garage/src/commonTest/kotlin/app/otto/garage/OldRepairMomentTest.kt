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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class OldRepairMomentTest {
    private val pacific = TimeZone.of("America/Los_Angeles")
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val sensor = ServiceEntry(ServiceWork.Described.of("Replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2026, 12, 22)), null, EntrySource.App)
    private val fix = Fix(FixSource.Logged(sensor), RepairKind.FrontOxygenSensor)
    private val failed = DiagnosisState.Failed(fix, local(22, 15), setOf(p0171), FixProof.Scan)
    private val file = MemoryFile()

    private fun local(day: Int, hour: Int): Instant = LocalDateTime(2026, 12, day, hour, 0).toInstant(pacific)

    private fun scan(at: Instant, vararg stored: String) = Scan(at, carScan(stored = codes(*stored)))

    private fun clear(at: Instant) = CodeClear(at, listOf(p0171), ClearEnd.Cleared, null)

    private suspend fun saved(state: DiagnosisState, scans: List<Scan>, clears: List<CodeClear> = emptyList()) {
        val case = Diagnosis(local(20, 12), null, setOf(p0171), listOf(RepairKind.FrontOxygenSensor), state)
        val car = SavedCar(civic, "Civic", null, scans, clears = clears, maintenance = MaintenanceLog(listOf(sensor)), diagnoses = listOf(case))
        GarageStore(file, KeptCopies()).save(Garage(listOf(car)))
        assertFalse("fixCountedFrom" in checkNotNull(file.text))
    }

    private fun garage() = SavedGarage(GarageStore(file, KeptCopies()), zone = { pacific })

    private suspend fun loaded(): DiagnosisState = garage().load().car(civic)!!.diagnoses.single().state

    @Test
    fun aRepairFailedByAClearFromTheEveningBeforeIsWaitingAgain() = runTest {
        saved(failed, listOf(scan(local(22, 9), "P0171"), scan(local(22, 15), "P0171")), listOf(clear(local(21, 18))))
        assertEquals(DiagnosisState.Fixed(fix.countedFrom(local(22, 9))), loaded())
    }

    @Test
    fun theScansAfterTheWrongFailureJudgeTheRepairAgain() = runTest {
        val cleanFor = local(22, 17) + 15.days
        saved(failed, listOf(scan(local(22, 9), "P0171"), scan(local(22, 15), "P0171"), scan(local(22, 17)), scan(cleanFor)), listOf(clear(local(21, 18)), clear(local(22, 16))))
        assertEquals(DiagnosisState.Confirmed(fix.countedFrom(local(22, 9)), cleanFor, FixProof.Scan), loaded())
    }

    @Test
    fun aRepairThatTrulyFailedStaysFailed() = runTest {
        saved(failed.copy(at = local(23, 9)), listOf(scan(local(22, 9), "P0171"), scan(local(23, 9), "P0171")), listOf(clear(local(22, 16))))
        assertEquals(failed.copy(fix = fix.countedFrom(local(22, 9)), at = local(23, 9)), loaded())
    }

    @Test
    fun aRepairThatWaitsIsTimedAndTheTimeIsSavedOnce() = runTest {
        saved(DiagnosisState.Fixed(fix), listOf(scan(local(21, 9), "P0171")))
        val garage = garage()
        garage.update { it.add(CarId("gti"), "GTI") }
        assertEquals(DiagnosisState.Fixed(fix.countedFrom(local(22, 0))), GarageStore(file, KeptCopies()).load().garage.car(civic)!!.diagnoses.single().state)
        assertTrue("fixCountedFrom" in checkNotNull(file.text))
    }

    @Test
    fun whatTheDriverSaidAndWhatTwoCleanWeeksProvedStays() = runTest {
        for (judged in listOf(DiagnosisState.Failed(fix, local(23, 9), emptySet(), FixProof.Driver), DiagnosisState.Confirmed(fix, local(22, 9) + 14.days, FixProof.Scan))) {
            saved(judged, listOf(scan(local(22, 9), "P0171")))
            assertEquals(judged, loaded())
        }
    }

    @Test
    fun aWrongFailureFromAnotherPhoneIsJudgedAgainWhenItArrives() = runTest {
        val case = Diagnosis(local(18, 12), null, setOf(p0171), listOf(RepairKind.FrontOxygenSensor), failed.copy(at = local(24, 9)))
        val scans = listOf(scan(local(21, 9), "P0171"), scan(local(24, 9), "P0171"))
        val car = SavedCar(civic, "Civic", null, scans, clears = listOf(clear(local(20, 18))), maintenance = MaintenanceLog(listOf(sensor)), diagnoses = listOf(case))
        val phone = SyncedPhone()
        phone.take(Garage(listOf(car)).parts())
        assertEquals(DiagnosisState.Fixed::class, phone.garage().car(civic)!!.diagnoses.single().state::class)
    }

    private fun Fix.countedFrom(at: Instant) = copy(source = FixSource.Logged(sensor, at))
}
