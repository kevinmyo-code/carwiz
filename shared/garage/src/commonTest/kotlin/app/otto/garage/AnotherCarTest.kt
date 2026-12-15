package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.obd.ScanOutcome
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class AnotherCarTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val civic = CarId("civic")
    private val corolla = CarId("corolla")
    private val pacifica = CarDetails("Chrysler", "Pacifica", 2019, null, null)
    private val file = MemoryFile()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()))
    private var outcome: ScanOutcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes()))

    private fun scanning(whileDecoding: suspend () -> Unit = {}) = Scanning(
        FakeRadio(),
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { _, _, _ -> Connection.Open(outcome) },
        readOpenLink = { _, _ -> Connection.Open(outcome) },
        decodeVin = {
            whileDecoding()
            VinDecode.Decoded(pacifica, emptySet())
        },
    )

    @Test
    fun pickingAnotherCarKeepsTheGarageCarItReturnsToButNoGarageCarIsSelected() {
        val picked = Garage().add(civic, "Civic").add(corolla, "Corolla").selectAnotherCar()
        assertEquals(SelectedCar.AnotherCar(returnsTo = corolla), picked.selected)
        assertNull(picked.ownCar)
    }

    @Test
    fun detailsHeardWhileAnotherCarIsPickedChangeNoGarageCarAndAddNone() {
        val picked = Garage().add(civic, "Civic").selectAnotherCar()
        assertEquals(picked, picked.hear(pacifica, Miles(64_000), setOf(CriticalDetail.Engine), at(2_000), CarId("new")))
    }

    @Test
    fun pickingAGarageCarSwitchesBack() {
        val picked = Garage().add(civic, "Civic").add(corolla, "Corolla").selectAnotherCar()
        assertEquals(SelectedCar.Own(civic), picked.select(civic).selected)
    }

    @Test
    fun deletingTheGarageCarBehindAnotherCarKeepsAnotherCarSelected() {
        val picked = Garage().add(civic, "Civic").add(corolla, "Corolla").selectAnotherCar()
        assertEquals(SelectedCar.AnotherCar(civic), picked.delete(corolla).selected)
        assertEquals(SelectedCar.AnotherCar(null), picked.delete(corolla).delete(civic).selected)
    }

    @Test
    fun pickingAnotherCarLeavesTheGarageFileAsItWasAndARestartSelectsTheGarageCar() = runTest {
        saved.update { it.add(civic, "Civic") }
        val before = file.text
        saved.update(Garage::selectAnotherCar)
        assertEquals(before, file.text)
        assertEquals(SelectedCar.AnotherCar(civic), saved.load().selected)
        assertEquals(SelectedCar.Own(civic), SavedGarage(GarageStore(file, KeptCopies())).load().selected)
    }

    @Test
    fun withAnotherCarSelectedARefreshWithNoVinFilesNothingOnTheCarReadBefore() = runTest {
        saved.update { it.add(civic, "Civic", civicVin) }
        val scanning = scanning()
        scanning.read(obdLink, civic)
        saved.update(Garage::selectAnotherCar)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null, stored = codes("P0300")))
        val before = file.text
        scanning.refresh(obdLink)
        assertEquals(before, file.text)
        assertEquals(1, saved.load().car(civic)!!.scans.size)
    }

    @Test
    fun withAnotherCarSelectedARefreshOfAnUnknownVinIsNeitherFiledAsAFirstScanNorOffered() = runTest {
        saved.update { it.hear(pacifica, null, emptySet(), at(500), CarId("told")).selectAnotherCar() }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0300")))
        val before = file.text
        val scanning = scanning()
        scanning.refresh(obdLink)
        assertEquals(before, file.text)
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun anotherCarPickedWhileARefreshDecodesItsVinStillKeepsTheRefreshOutOfTheGarage() = runTest {
        saved.update { it.hear(pacifica, null, emptySet(), at(500), CarId("told")) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0300")))
        val before = saved.load().selectAnotherCar()
        scanning(whileDecoding = { saved.update(Garage::selectAnotherCar) }).refresh(obdLink)
        assertEquals(before, saved.load())
    }

    @Test
    fun withAnotherCarSelectedAGuestReadOfAGarageCarsExactVinFilesOnItAndKeepsAnotherCarReturningToThatCar() = runTest {
        saved.update { it.add(civic, "Civic", civicVin).add(corolla, "Corolla").selectAnotherCar() }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0300")))
        scanning().read(obdLink, ScanUse.Guest(SinceClearedAsk.Skip))
        assertEquals(1, saved.load().car(civic)!!.scans.size)
        assertEquals(SelectedCar.AnotherCar(returnsTo = civic), saved.load().selected)
    }

    @Test
    fun addingTheScannedCarWhileAnotherCarIsPickedKeepsAnotherCarAndReturnsToTheNewCar() = runTest {
        saved.update { it.add(civic, "Civic", civicVin).selectAnotherCar() }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0300")))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        scanning.addCar("Corolla")
        assertEquals(SelectedCar.AnotherCar(returnsTo = CarId("new")), saved.load().selected)
        assertEquals(1, saved.load().car(CarId("new"))!!.scans.size)
    }

    @Test
    fun notMineOnTheNewCarSheetPicksAnotherCar() = runTest {
        saved.update { it.add(civic, "Civic", civicVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0300")))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        val before = file.text
        scanning.notMine()
        assertEquals(SelectedCar.AnotherCar(returnsTo = civic), saved.load().selected)
        assertEquals(before, file.text)
    }

    @Test
    fun withAnotherCarSelectedARefreshOfAGarageCarsExactVinFilesOnItAndKeepsAnotherCarSelected() = runTest {
        saved.update { it.add(civic, "Civic", civicVin).selectAnotherCar() }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0300")))
        scanning().refresh(obdLink)
        assertEquals(1, saved.load().car(civic)!!.scans.size)
        assertEquals(SelectedCar.AnotherCar(civic), saved.load().selected)
    }
}
