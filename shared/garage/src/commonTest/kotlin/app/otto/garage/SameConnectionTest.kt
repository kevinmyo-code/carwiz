package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.ScanOutcome
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class SameConnectionTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val sedan = CarId("sedan")
    private val truck = CarId("truck")
    private val guest = ScanUse.Guest(SinceClearedAsk.Skip)
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private var outcome: ScanOutcome = ScanOutcome.NoCar(cloneProfile)

    private val scanning = Scanning(
        FakeRadio(),
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { _, _, _ -> Connection.Open(outcome) },
        readOpenLink = { _, _ -> Connection.Open(outcome) },
        decodeVin = { VinDecode.Failed(LookupProblem.Unreachable) },
    )

    private suspend fun aSedanAndATruckWithNoVin() = saved.update { it.add(sedan, "Sedan", civicVin).add(truck, "Truck") }

    private fun carAnswers(scan: ScanOutcome) {
        outcome = scan
    }

    private fun withNoVin(vararg codes: String) = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes(*codes)))

    private suspend fun storedCodes(car: CarId) = saved.load().car(car)!!.scans.map { it.reads.stored }

    @Test
    fun aPickedCarDoesNotTakeAScanWithNoVinAfterThisConnectionGaveAnotherCarsVin() = runTest {
        aSedanAndATruckWithNoVin()
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(civicVin)))
        scanning.read(dongle, target = null)
        carAnswers(withNoVin("P0420"))
        assertEquals(sedan, assertIs<ReadEnd.Filed>(scanning.read(dongle, target = truck)).car)
        assertEquals(listOf(codes(), codes("P0420")), storedCodes(sedan))
        assertEquals(emptyList(), storedCodes(truck))
    }

    @Test
    fun aGuestReadWithNoVinAfterThisConnectionGaveAGarageCarsVinIsThatCars() = runTest {
        aSedanAndATruckWithNoVin()
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(civicVin)))
        scanning.read(dongle, target = null)
        carAnswers(withNoVin("P0420"))
        assertEquals(sedan, assertIs<ReadEnd.Filed>(scanning.read(dongle, guest)).car)
    }

    @Test
    fun aScanThatFailsKeepsTheCarWhoseVinThisConnectionGave() = runTest {
        aSedanAndATruckWithNoVin()
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(civicVin)))
        scanning.read(dongle, target = null)
        carAnswers(ScanOutcome.NoCar(cloneProfile))
        assertIs<ReadEnd.Failed>(scanning.read(dongle, target = truck))
        carAnswers(withNoVin("P0420"))
        scanning.refresh(dongle)
        assertEquals(listOf(codes(), codes("P0420")), storedCodes(sedan))
        assertEquals(emptyList(), storedCodes(truck))
    }

    @Test
    fun aPickedCarTakesAScanWithNoVinOnceTheLinkHasDropped() = runTest {
        aSedanAndATruckWithNoVin()
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(civicVin)))
        scanning.read(dongle, target = null)
        scanning.onAdapter.linkDropped()
        carAnswers(withNoVin("P0420"))
        assertEquals(truck, assertIs<ReadEnd.Filed>(scanning.read(dongle, target = truck)).car)
        assertEquals(listOf(codes("P0420")), storedCodes(truck))
    }

    @Test
    fun dismissingTheNewCarSheetKeepsTheScansOnTheCarPickedOnThisConnection() = runTest {
        aSedanAndATruckWithNoVin()
        carAnswers(withNoVin())
        scanning.read(dongle, target = truck)
        assertIs<ReadEnd.Unfiled>(scanning.read(dongle, target = null))
        scanning.dismiss()
        carAnswers(withNoVin("P0420"))
        scanning.refresh(dongle)
        assertEquals(listOf(codes(), codes("P0420")), storedCodes(truck))
    }

    @Test
    fun aFriendsCarThatTheUserClaimsAsTheirOwnTakesItsScansFromThenOn() = runTest {
        saved.update { it.add(truck, "Truck") }
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(corollaVin)))
        assertIs<ReadEnd.Looked>(scanning.read(dongle, guest))
        assertIs<ReadEnd.Unfiled>(scanning.read(dongle, target = truck))
        scanning.claim(truck)
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0420"))))
        scanning.refresh(dongle)
        assertEquals(corollaVin, saved.load().car(truck)!!.vin)
        assertEquals(listOf(codes(), codes("P0420")), storedCodes(truck))
    }

    @Test
    fun aFriendsCarWithNoVinAsksWhichCarItIsWhenItIsScannedForTheUsersCar() = runTest {
        saved.update { it.add(truck, "Truck") }
        carAnswers(withNoVin("P0300"))
        assertIs<ReadEnd.Looked>(scanning.read(dongle, guest))
        assertIs<ReadEnd.Unfiled>(scanning.read(dongle, target = truck))
        assertIs<ScanState.NewCar>(scanning.state.value)
        assertEquals(emptyList(), storedCodes(truck))
    }

    @Test
    fun aFriendsVinIsForgottenWithTheRestOfTheData() = runTest {
        saved.update { it.add(truck, "Truck") }
        carAnswers(ScanOutcome.Scanned(cloneProfile, carScan(corollaVin)))
        assertIs<ReadEnd.Looked>(scanning.read(dongle, guest))
        assertEquals(AdapterPlace.GuestCar, scanning.onAdapter.place())
        scanning.onAdapter.forget()
        scanning.read(dongle, target = truck)
        assertIs<AdapterPlace.UnknownCar>(scanning.onAdapter.place())
    }
}
