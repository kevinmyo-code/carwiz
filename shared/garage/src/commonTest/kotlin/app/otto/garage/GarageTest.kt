package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class GarageTest {
    private val corolla = CarId("corolla")
    private val civic = CarId("civic")
    private val twoCars = Garage().add(civic, "Daily driver", civicVin).add(corolla, "Mum's Corolla")
    private val toldCorolla = Garage().add(corolla, "New car").tell(corolla, CarDetails("Toyota", "Corolla", 2018, null, null))

    private fun decodedAs(make: String, model: String, year: Int) = VinDecode.Decoded(CarDetails(make, model, year, null, null), emptySet())

    @Test
    fun addedCarIsListedAndSelected() {
        assertEquals(listOf("Daily driver", "Mum's Corolla"), twoCars.cars.map { it.name })
        assertEquals(SelectedCar.Own(corolla), twoCars.selected)
    }

    @Test
    fun renameKeepsTheCarAndItsPlace() {
        val renamed = twoCars.rename(civic, "Work car")
        assertEquals(listOf("Work car", "Mum's Corolla"), renamed.cars.map { it.name })
        assertEquals(civicVin, renamed.car(civic)?.vin)
    }

    @Test
    fun whatTheUserTellsIsAddedToWhatTheyToldBefore() {
        val told = twoCars
            .tell(corolla, CarDetails("Toyota", null, 2018, null, null))
            .tell(corolla, CarDetails(null, "Corolla", 2019, null, Fuel.Hybrid))
        assertEquals(CarDetails("Toyota", "Corolla", 2019, null, Fuel.Hybrid), told.car(corolla)?.told)
        assertEquals(CarDetails.None, told.car(civic)?.told)
    }

    @Test
    fun anOdometerReadingIsSavedOnTheCar() {
        val reading = OdometerReading(Miles(64_000), at(1_700_000_000), OdometerSource.Told)
        assertEquals(reading, twoCars.readOdometer(corolla, reading).car(corolla)?.odometers?.told)
    }

    @Test
    fun detailsForACarThatIsGoneChangeNothing() {
        val gone = CarId("gone")
        assertEquals(twoCars, twoCars.tell(gone, CarDetails("Toyota", null, null, null, null)))
        assertEquals(twoCars, twoCars.readOdometer(gone, OdometerReading(Miles(1), at(1), OdometerSource.Told)))
    }

    @Test
    fun deletingTheSelectedCarSelectsTheFirstLeft() {
        val left = twoCars.delete(corolla)
        assertEquals(listOf(civic), left.cars.map { it.id })
        assertEquals(SelectedCar.Own(civic), left.selected)
    }

    @Test
    fun deletingTheLastCarLeavesNothingSelected() {
        assertNull(Garage().add(civic, "Daily driver").delete(civic).selected)
    }

    @Test
    fun deletingAnotherCarKeepsTheSelection() {
        assertEquals(SelectedCar.Own(corolla), twoCars.delete(civic).selected)
    }

    @Test
    fun scanWithASavedVinGoesToThatCarAndSelectsIt() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(civicVin)), target = FilingTarget.UserPicked(corolla)))
        assertEquals(civic, received.car)
        assertEquals(SelectedCar.Own(civic), received.garage.selected)
        assertEquals(1, received.garage.car(civic)?.scans?.size)
        assertEquals(0, received.garage.car(corolla)?.scans?.size)
    }

    @Test
    fun newVinOnACarWithoutOneIsClaimedByThatCar() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(corollaVin)), target = FilingTarget.UserPicked(corolla)))
        assertEquals(corolla, received.car)
        assertEquals(corollaVin, received.garage.car(corolla)?.vin)
    }

    @Test
    fun newVinOnACarWithAnotherVinIsAnUnknownCarThatCouldBeACarWithoutAVin() {
        val received = assertIs<Received.UnknownCar>(twoCars.receive(scan(10, carScan(corollaVin)), target = FilingTarget.UserPicked(civic)))
        assertEquals(listOf(corolla), received.couldBe.map { it.id })
    }

    @Test
    fun newVinWithNoTargetIsAnUnknownCarThatCouldBeACarWithoutAVin() {
        val received = assertIs<Received.UnknownCar>(twoCars.receive(scan(10, carScan(corollaVin)), target = null))
        assertEquals(listOf(corolla), received.couldBe.map { it.id })
    }

    @Test
    fun newVinWhenEveryCarHasAVinCouldBeNoSavedCar() {
        val withVins = Garage().add(civic, "Daily driver", civicVin)
        val received = assertIs<Received.UnknownCar>(withVins.receive(scan(10, carScan(corollaVin)), target = null))
        assertEquals(emptyList(), received.couldBe)
    }

    @Test
    fun scanWithoutAVinGoesToTheTarget() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10), target = FilingTarget.UserPicked(civic)))
        assertEquals(civic, received.car)
        assertEquals(civicVin, received.garage.car(civic)?.vin)
    }

    @Test
    fun scanWithoutAVinOrATargetIsAnUnknownCarThatCouldBeAnyCar() {
        val received = assertIs<Received.UnknownCar>(twoCars.receive(scan(10), target = null))
        assertEquals(listOf(civic, corolla), received.couldBe.map { it.id })
    }

    @Test
    fun addingTheUnknownCarKeepsItsVinAndScan() {
        val scan = scan(10, carScan(corollaVin))
        val garage = twoCars.add(CarId("new"), "Corolla", corollaVin, listOf(scan))
        assertEquals(listOf(scan), garage.car(CarId("new"))?.scans)
        assertEquals(SelectedCar.Own(CarId("new")), garage.selected)
    }

    @Test
    fun aRefreshWithNewCodesIsFiledUnderItsCarAndKeepsTheSelection() {
        val first = (twoCars.receive(scan(10, carScan(civicVin)), target = null) as Received.Saved).garage.select(corolla)
        val refreshed = first.refresh(scan(20, carScan(civicVin, stored = codes("P0420"))), lastRead = null)
        assertEquals(listOf(at(10), at(20)), refreshed.car(civic)?.scans?.map { it.at })
        assertEquals(SelectedCar.Own(corolla), refreshed.selected)
    }

    @Test
    fun aRefreshThatFindsNothingNewIsNotFiled() {
        val first = (twoCars.receive(scan(10, carScan(civicVin)), target = null) as Received.Saved).garage
        assertEquals(first, first.refresh(scan(20, carScan(civicVin)), lastRead = null))
    }

    @Test
    fun aRefreshThatCouldNotReadTheStoredCodesIsNotFiled() {
        val first = (twoCars.receive(scan(10, carScan(civicVin)), target = null) as Received.Saved).garage
        val engineOff = carScan(civicVin, stored = Reading.NotRead.NoData, pending = Reading.NotRead.NoData)
        assertEquals(first, first.refresh(scan(20, engineOff), lastRead = null))
    }

    @Test
    fun aRefreshOfAnUnknownCarIsNotFiled() {
        assertEquals(twoCars, twoCars.refresh(scan(20, carScan(corollaVin)), lastRead = null))
    }

    @Test
    fun aScanThatReadTheOdometerSavesItOnTheCarInMilesAsFromTheCar() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(civicVin, odometer = kilometres(123_456.7))), target = null))
        assertEquals(OdometerReading(Miles(76_712), at(10), OdometerSource.Car), received.garage.car(civic)?.odometers?.car)
    }

    @Test
    fun aScanFromACarWithoutTheOdometerSavesNoReading() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(civicVin)), target = null))
        assertEquals(OdometerReadings.None, received.garage.car(civic)?.odometers)
    }

    @Test
    fun aReadingFromTheCarNeverReplacesTheToldReading() {
        val told = OdometerReading(Miles(80_000), at(5), OdometerSource.Told)
        val received = twoCars.readOdometer(civic, told).receive(scan(10, carScan(civicVin, odometer = kilometres(48_280.3))), target = null)
        val odometers = assertIs<Received.Saved>(received).garage.car(civic)?.odometers
        assertEquals(told, odometers?.told)
        assertEquals(Miles(30_000), odometers?.car?.miles)
    }

    @Test
    fun anAllZeroOdometerIsNotSavedSoItCannotOutrankTheToldReading() {
        val told = OdometerReading(Miles(80_000), at(5), OdometerSource.Told)
        val received = twoCars.readOdometer(civic, told).receive(scan(10, carScan(civicVin, odometer = kilometres(0.0))), target = null)
        val odometers = assertIs<Received.Saved>(received).garage.car(civic)?.odometers
        assertEquals(null, odometers?.car)
        assertEquals(told, odometers?.current)
    }

    @Test
    fun aRefreshWithoutAVinFromAMovedAdapterNeverSavesItsOdometerOnTheLinkedCar() {
        val first = (twoCars.receive(scan(10, carScan(civicVin, odometer = kilometres(100.0))), target = null) as Received.Saved).garage
        val before = first.car(civic)?.odometers
        val otherCar = carScan(stored = codes("P0171"), odometer = kilometres(90_000.0))
        val refreshed = first.refresh(scan(20, otherCar), lastRead = civic)
        assertEquals(2, refreshed.car(civic)?.scans?.size)
        assertEquals(before, refreshed.car(civic)?.odometers)
        assertEquals(before, first.refresh(scan(30, carScan(odometer = kilometres(90_000.0))), lastRead = civic).car(civic)?.odometers)
    }

    @Test
    fun aScanWithoutAVinFiledToItsTargetSavesNoOdometer() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(odometer = kilometres(160.9))), target = FilingTarget.UserPicked(corolla)))
        assertEquals(OdometerReadings.None, received.garage.car(corolla)?.odometers)
    }

    @Test
    fun anOdometerBeyondWhatACarCouldShowIsNotSaved() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(civicVin, odometer = kilometres(429_496_729.5))), target = null))
        assertEquals(OdometerReadings.None, received.garage.car(civic)?.odometers)
    }

    @Test
    fun aRefreshThatFindsNoNewCodesStillSavesTheNewOdometerButNoScan() {
        val first = (twoCars.receive(scan(10, carScan(civicVin, odometer = kilometres(100.0))), target = null) as Received.Saved).garage
        val refreshed = first.refresh(scan(20, carScan(civicVin, odometer = kilometres(160.9))), lastRead = null)
        assertEquals(listOf(at(10)), refreshed.car(civic)?.scans?.map { it.at })
        assertEquals(OdometerReading(Miles(100), at(20), OdometerSource.Car), refreshed.car(civic)?.odometers?.car)
    }

    @Test
    fun aCarAddedFromAScanKeepsTheOdometerTheScanRead() {
        val garage = twoCars.add(CarId("new"), "Corolla", corollaVin, listOf(scan(10, carScan(corollaVin, odometer = kilometres(160.9)))))
        assertEquals(OdometerReading(Miles(100), at(10), OdometerSource.Car), garage.car(CarId("new"))?.odometers?.car)
    }

    @Test
    fun aRefreshWithoutAVinGoesToTheCarTheLinkIsReading() {
        val refreshed = twoCars.refresh(scan(20, carScan(stored = codes("P0171"))), lastRead = corolla)
        assertEquals(1, refreshed.car(corolla)?.scans?.size)
    }

    @Test
    fun theFirstRefreshOfTheOnlyCarWhoseVinDecodesToTheCarTheUserToldIsFiledOnItWithItsVin() {
        val refreshed = toldCorolla.refresh(scan(20, carScan(corollaVin, stored = codes("P0171"))), lastRead = null, firstScanDecode = decodedAs("TOYOTA", "Corolla", 2018))
        assertEquals(corollaVin, refreshed.car(corolla)?.vin)
        assertEquals(listOf(at(20)), refreshed.car(corolla)?.scans?.map { it.at })
    }

    @Test
    fun aFirstRefreshWhoseVinDecodesToAnotherCarIsNotFiled() {
        assertEquals(toldCorolla, toldCorolla.refresh(scan(20, carScan(civicVin)), lastRead = null, firstScanDecode = decodedAs("HONDA", "Civic", 2016)))
    }

    @Test
    fun aFirstRefreshWhoseVinCouldNotBeDecodedIsNotFiled() {
        assertEquals(toldCorolla, toldCorolla.refresh(scan(20, carScan(corollaVin)), lastRead = null, firstScanDecode = VinDecode.Failed(LookupProblem.Unreachable)))
    }

    @Test
    fun aFirstRefreshIsComparedOnlyWithWhatTheUserToldAndNeedsTheModelOrTheYear() {
        val yearOnly = Garage().add(corolla, "New car").tell(corolla, CarDetails(null, null, 2018, null, null))
        assertEquals(corollaVin, yearOnly.refresh(scan(20, carScan(corollaVin)), lastRead = null, firstScanDecode = decodedAs("TOYOTA", "Corolla", 2018)).car(corolla)?.vin)
        val makeOnly = Garage().add(corolla, "New car").tell(corolla, CarDetails("Toyota", null, null, null, null))
        assertEquals(makeOnly, makeOnly.refresh(scan(20, carScan(corollaVin)), lastRead = null, firstScanDecode = decodedAs("TOYOTA", "Corolla", 2018)))
    }

    @Test
    fun aRefreshWithAnUnknownVinNeverGoesToTheOnlyCarOnceItHasBeenScanned() {
        val scanned = Garage().add(corolla, "New car", scans = listOf(scan(10)))
        assertEquals(scanned, scanned.refresh(scan(20, carScan(civicVin)), lastRead = corolla))
    }
}
