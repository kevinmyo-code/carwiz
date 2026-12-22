package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.DriveSince
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Vin
import app.otto.obd.DtcCode
import app.otto.obd.KilometresCounted
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class EstimatedOdometerTest {
    private val civic = CarId("civic")
    private val start = Instant.parse("2026-12-01T12:00:00Z")
    private val told = OdometerReading(Miles(50_000), start, OdometerSource.Told)
    private val garage = Garage().add(civic, "Civic", civicVin).readOdometer(civic, told)

    private fun counting(kilometres: Int, days: Int, vin: Vin? = civicVin) = Scan(start + days.days, carScan(vin).copy(kilometresCounted = KilometresCounted(kilometres, computers = 1)))

    private fun Garage.scanned(scan: Scan) = (receive(scan, FilingTarget.UserPicked(civic)) as? Received.Saved)?.garage ?: this

    private fun Garage.refreshed(scan: Scan) = refresh(scan, onAdapter = civic)

    private val Garage.odometers get() = car(civic)!!.odometers

    private fun estimated(miles: Int, days: Int) = OdometerReading(Miles(miles), start + days.days, OdometerSource.Estimated)

    private val driven = garage.scanned(counting(1_000, 0)).refreshed(counting(1_322, 4))

    @Test
    fun aRefreshWithNothingNewStillMovesTheMileage() {
        assertEquals(1, driven.car(civic)?.scans?.size)
        assertEquals(estimated(50_200, 4), driven.odometers.current)
        assertEquals(told, driven.odometers.told)
    }

    @Test
    fun aCountCountsOnlyForTheCarWhoseVinTheScanRead() {
        assertEquals(driven, driven.scanned(counting(9_000, 9, corollaVin)))
        assertEquals(driven.odometers, driven.scanned(counting(9_000, 9, vin = null)).odometers)
    }

    @Test
    fun theEstimateOutlivesARestart() = runTest {
        val file = MemoryFile()
        SavedGarage(GarageStore(file, KeptCopies())).update { driven }
        val restarted = SavedGarage(GarageStore(file, KeptCopies()))
        assertEquals(estimated(50_200, 4), restarted.load().odometers.current)
        assertEquals(estimated(50_300, 8), restarted.load().refreshed(counting(1_483, 8)).odometers.current)
    }

    @Test
    fun theEstimateMakesAServiceDue() {
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 12, 1)), Miles(45_100), EntrySource.App)
        val serviced = driven.logService(civic, oil)
        assertEquals(estimated(50_200, 4), serviced.odometers.current)
        assertIs<ServiceDue.Overdue>(serviced.car(civic)!!.serviceDue(start + 4.days).single { it.item == ServiceItem.OilChange })
    }

    private fun Garage.loggedToday(miles: Int) =
        logService(civic, ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 12, 5)), Miles(miles), EntrySource.App), null, start + 4.days, TimeZone.UTC)

    @Test
    fun aMileageTheUserWroteDownWinsOverAHigherEstimate() {
        assertEquals(OdometerReading(Miles(50_180), start + 4.days, OdometerSource.Told), driven.loggedToday(50_180).odometers.current)
    }

    @Test
    fun aServiceSavedAtTheEstimateDoesNotMakeItAToldMileage() {
        assertEquals(driven.odometers, driven.loggedToday(50_200).odometers)
        assertEquals(driven.odometers, driven.loggedToday(50_190).odometers)
    }

    @Test
    fun aServiceFromBeforeTheEstimateLeavesItAlone() {
        val brakes = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate(2026, 12, 3)), Miles(50_100), EntrySource.App)
        assertEquals(driven.odometers, driven.logService(civic, brakes, null, start + 4.days, TimeZone.UTC).odometers)
    }

    @Test
    fun aServiceFromBeforeTheEstimateWithAHigherMileageShowsTheEstimateRanLow() {
        val brakes = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate(2026, 12, 3)), Miles(50_400), EntrySource.App)
        assertEquals(Miles(50_400), driven.logService(civic, brakes, null, start + 4.days, TimeZone.UTC).odometers.current?.miles)
    }

    @Test
    fun aNoteAddedToAServiceSavedAtTheEstimateLeavesTheMileageAlone() {
        val later = driven.loggedToday(50_200).refreshed(counting(1_483, 5))
        val entry = later.car(civic)!!.maintenance.entries.single()
        assertEquals(later.odometers, later.editService(civic, entry, entry.copy(details = EntryDetails(note = EntryNote.of("Synthetic"))), start + 5.days, TimeZone.UTC).odometers)
    }

    @Test
    fun aLogbookSharedWithABuyerHoldsNoEstimate() {
        assertEquals(Miles(50_000), driven.car(civic)?.sharedLogbook(LogbookShare(vin = false, details = false, codes = false))?.miles)
    }

    private val drove = DriveSince(start, start + 1.days, start + 2.days, 80.5)

    @Test
    fun aSyncedChangeToTheCarKeepsWhatItDrove() {
        val driven = garage.car(civic)!!.odometers.driving(drove)
        val synced = garage.car(civic)!!.copy(odometers = driven).placing(listOf(CarPiece.Named("Moose", byOtto = false)))
        assertEquals(estimated(50_050, 2), synced.odometers.current)
    }

    @Test
    fun aVinThatWasMissingOrMistypedKeepsWhatTheCarDrove() {
        val noVin = SavedCar(civic, "Moose", vin = null, emptyList(), odometers = garage.odometers.driving(drove))
        assertEquals(estimated(50_050, 2), noVin.placing(listOf(CarPiece.Identity(civicVin))).odometers.current)
        assertEquals(estimated(50_050, 2), noVin.withVin(corollaVin).withVin(civicVin).odometers.current)
    }

    @Test
    fun aDiagnosisKeepsTheMileageThatWasReadAndNotTheEstimate() {
        val diagnosed = driven.diagnosed(civic, start + 4.days, setOf(DtcCode.parse("P0301")!!), listOf(RepairKind.entries.first()))
        assertEquals(Miles(50_000), diagnosed.car(civic)?.diagnoses?.single()?.miles)
    }

    @Test
    fun aCarThatGetsAnotherVinStartsItsCountAgain() {
        assertNull(driven.car(civic)!!.placing(listOf(CarPiece.Identity(corollaVin))).odometers.counted)
    }
}
