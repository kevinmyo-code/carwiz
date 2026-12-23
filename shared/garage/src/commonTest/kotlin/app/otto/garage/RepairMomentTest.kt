package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class RepairMomentTest {
    private val pacific = TimeZone.of("America/Los_Angeles")
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val sensor = ServiceEntry(ServiceWork.Described.of("Replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2026, 12, 22)), null, EntrySource.App)
    private val garage = Garage().add(civic, "Civic").diagnosed(civic, local(20, 12), setOf(p0171), listOf(RepairKind.FrontOxygenSensor))

    private fun local(day: Int, hour: Int, minute: Int = 0): Instant = LocalDateTime(2026, 12, day, hour, minute).toInstant(pacific)

    private fun Garage.scanned(at: Instant, vararg stored: String) =
        (receive(Scan(at, carScan(stored = codes(*stored))), FilingTarget.UserPicked(civic)) as Received.Saved).garage

    private fun Garage.refreshed(at: Instant, vararg stored: String) = refresh(Scan(at, carScan(stored = codes(*stored))), onAdapter = civic)

    private fun Garage.cleared(at: Instant) = cleared(civic, CodeClear(at, listOf(p0171), ClearEnd.Cleared, null))

    private fun Garage.logged(at: Instant) = logService(civic, sensor, FixFor(p0171, RepairKind.FrontOxygenSensor), at, pacific)

    private fun assertState(expected: KClass<out DiagnosisState>, garage: Garage) = assertEquals(expected, garage.car(civic)!!.diagnoses.single().state::class)

    @Test
    fun aCleanScanOnTheMorningOfTheRepairDoesNotFailIt() =
        assertState(DiagnosisState.Fixed::class, garage.scanned(local(22, 8)).scanned(local(22, 11), "P0171").logged(local(22, 15)).refreshed(local(22, 15, 5), "P0171"))

    @Test
    fun aClearOnTheEveningBeforeTheRepairDoesNotFailIt() =
        assertState(DiagnosisState.Fixed::class, garage.cleared(local(21, 18)).scanned(local(22, 9), "P0171").logged(local(22, 15)).refreshed(local(22, 15, 5), "P0171"))

    @Test
    fun aRepairLoggedTheSameDayIsNotAskedAboutForHalfADay() {
        val car = garage.logged(local(22, 15)).car(civic)!!
        assertNull(car.repairToTap(local(22, 15) + 11.hours))
        assertNull(car.repairToAsk(local(22, 15) + 11.hours))
        assertNotNull(car.repairToTap(local(22, 15) + 12.hours))
        assertNotNull(car.repairToAsk(local(22, 15) + 12.hours))
    }

    @Test
    fun theCodeBackAfterAClearOnTheDayOfTheRepairFailsIt() =
        assertState(DiagnosisState.Failed::class, garage.scanned(local(22, 9), "P0171").logged(local(22, 15)).cleared(local(22, 16)).scanned(local(22, 18), "P0171"))

    @Test
    fun theCodeBackAfterAClearJustBeforeTheRepairWasLoggedFailsItOnceAScanSawItGone() {
        val clean = garage.scanned(local(22, 9), "P0171").cleared(local(22, 14)).scanned(local(22, 14, 30)).logged(local(22, 15)).refreshed(local(22, 15, 5))
        assertState(DiagnosisState.Fixed::class, clean)
        assertState(DiagnosisState.Failed::class, clean.scanned(local(23, 9), "P0171"))
    }

    @Test
    fun onAnEarlierDayAClearBeforeTheCodeWasFoundAgainDoesNotFailTheRepair() {
        val before = garage.cleared(local(22, 9)).scanned(local(22, 11), "P0171")
        assertState(DiagnosisState.Fixed::class, before.logged(local(23, 10)).refreshed(local(23, 10, 5), "P0171"))
    }

    @Test
    fun onAnEarlierDayAClearTheEveningBeforeDoesNotFailTheRepair() =
        assertState(DiagnosisState.Fixed::class, garage.cleared(local(21, 18)).logged(local(23, 10)).refreshed(local(23, 10, 5), "P0171"))

    @Test
    fun onAnEarlierDayAClearAfterTheCodeWasLastFoundFailsTheRepairWhenItComesBack() {
        val before = garage.scanned(local(22, 11), "P0171").cleared(local(22, 16))
        assertState(DiagnosisState.Failed::class, before.logged(local(23, 10)).refreshed(local(23, 10, 5), "P0171"))
    }

    @Test
    fun aRepairMovedToAnEarlierDayCountsFromThatDay() {
        val yesterday = sensor.copy(done = DoneWhen.On(LocalDate(2026, 12, 21)))
        val moved = garage.logged(local(22, 15)).editService(civic, sensor, yesterday, local(22, 15, 5), pacific)
        assertEquals(local(21, 0), (moved.car(civic)!!.diagnoses.single().state as DiagnosisState.Fixed).fix.at)
    }

    @Test
    fun aRepairWithOnlyItsWordsChangedKeepsTheMomentItWasLogged() {
        val reworded = sensor.copy(work = ServiceWork.Described.of("Replaced the upstream O2 sensor")!!)
        val edited = garage.logged(local(22, 15)).editService(civic, sensor, reworded, local(22, 15) + 30.minutes, pacific)
        assertEquals(local(22, 15), (edited.car(civic)!!.diagnoses.single().state as DiagnosisState.Fixed).fix.at)
    }

    @Test
    fun aCleanScanTwoWeeksAfterItWasLoggedConfirmsIt() {
        val logged = garage.logged(local(22, 15))
        assertState(DiagnosisState.Fixed::class, logged.scanned(local(22, 14) + 14.days))
        assertState(DiagnosisState.Confirmed::class, logged.scanned(local(22, 15) + 14.days))
    }
}
