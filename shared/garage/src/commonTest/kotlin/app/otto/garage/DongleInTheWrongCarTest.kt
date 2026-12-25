package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DongleInTheWrongCarTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val moose = CarId("moose")
    private val truck = CarId("truck")
    private val toldJeep = CarDetails("Jeep", "Cherokee", 1998, engine = null, fuel = null)
    private val truckDetails = CarDetails("Ford", "F-150", 2016, engine = null, fuel = null)
    private val truckVin = civicVin
    private val jeepAnswers = healthyCar + mapOf("0100" to "4100BFBFA813", "0902" to "NO DATA", "03" to "43010133", "0105" to "410587", "010D" to "410D00")
    private val truckAnswers = jeepAnswers + vinReply(truckVin) + ("03" to "43010420")
    private val radio = FakeRadio().apply { replies = jeepAnswers }
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val driveFiles = MemoryDriveFiles()
    private val moving = "010D" to "410D3C"
    private var decode: VinDecode = VinDecode.Decoded(truckDetails, emptySet())

    private fun TestScope.watch() = carWatch(radio, saved, MutableStateFlow(false), driveFiles = driveFiles, decoder = { decode })

    private suspend fun TestScope.scannedInMoose(told: CarDetails = toldJeep): CarWatch {
        saved.update { it.add(moose, "Moose").tell(moose, told) }
        return watch().also { assertIs<ReadEnd.Filed>(it.scanning.read(dongle, target = moose)) }
    }

    private fun TestScope.dongleMovesToTheTruck() {
        radio.replies = truckAnswers
        radio.links.last().drop()
        advanceTimeBy(1.minutes)
    }

    private suspend fun mooseTookTheTrucksVin(scanned: Instant) = saved.update { garage ->
        garage.copy(cars = garage.cars.map { it.copy(vin = truckVin, decode = decode, scans = it.scans + Scan(scanned, carScan(truckVin, stored = codes("P0300")))) })
    }

    private suspend fun car(id: CarId) = saved.load().car(id)!!

    private suspend fun storedCodes(id: CarId) = car(id).scans.map { it.reads.stored }

    @Test
    fun aVinOfAnotherMakeIsAskedAboutAndNotSavedOnThePickedCar() = runTest {
        val watch = scannedInMoose()
        dongleMovesToTheTruck()
        assertNull(car(moose).vin)
        assertEquals(listOf(codes("P0133")), storedCodes(moose))
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertEquals(truckDetails, offer.read)
        assertEquals(moose, offer.clashes?.id)
        assertEquals(truckDetails, assertIs<AdapterPlace.UnknownCar>(watch.adapterPlace()).read)
    }

    @Test
    fun aCarOfTheGarageThatTheVinDescribesIsOfferedFirst() = runTest {
        saved.update { it.add(truck, "Truck").tell(truck, truckDetails.copy(model = "F150")) }
        val watch = scannedInMoose()
        dongleMovesToTheTruck()
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertEquals(truck, offer.likely?.id)
        assertEquals(listOf(truck, moose), offer.couldBe.map { it.id })
        watch.scanning.claim(truck)
        assertEquals(truckVin, car(truck).vin)
        assertEquals(truck, saved.load().ownCar)
    }

    @Test
    fun aCarThatHasGivenNoVinIsAskedAboutEvenWithNoLookUp() = runTest {
        decode = VinDecode.Failed(LookupProblem.Unreachable)
        val watch = scannedInMoose(told = CarDetails.None)
        dongleMovesToTheTruck()
        assertNull(car(moose).vin)
        assertNull(assertIs<ScanState.NewCar>(watch.scanning.state.value).clashes)
    }

    @Test
    fun aScanFromThePageOfTheWrongCarAsksToo() = runTest {
        val watch = scannedInMoose()
        dongleMovesToTheTruck()
        watch.scanning.dismiss()
        assertIs<ReadEnd.Unfiled>(watch.scanning.read(dongle, target = moose))
        assertNull(car(moose).vin)
    }

    @Test
    fun aCallThatConnectsSaysWhatTheVinDescribes() = runTest {
        val watch = scannedInMoose()
        dongleMovesToTheTruck()
        assertEquals(truckDetails, assertIs<GuidedStep.NeedsName>(watch.guided.connect(within = 8.seconds)).found?.read)
    }

    @Test
    fun aNewVinThatFitsThePickedCarIsAskedAboutToo() = runTest {
        radio.replies = truckAnswers
        saved.update { it.add(truck, "Truck").tell(truck, truckDetails.copy(model = "F150", year = 2015)) }
        val watch = watch()
        watch.use(dongle)
        assertNull(car(truck).vin)
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertEquals(truck, offer.mainChoice?.id)
        assertNull(offer.clashes)
        assertTrue(assertIs<AdapterPlace.UnknownCar>(watch.adapterPlace()).mayBePicked)
        watch.scanning.claim(truck)
        assertEquals(truckVin, car(truck).vin)
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
    }

    @Test
    fun aNewVinOffersToAddACarFirstWhenThePickedCarIsNotKnownToFit() = runTest {
        radio.replies = truckAnswers
        saved.update { it.add(moose, "Moose") }
        val watch = watch()
        watch.use(dongle)
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertTrue(offer.addIsMain)
        assertEquals(listOf(moose), offer.couldBe.map { it.id })
    }

    @Test
    fun sayingItIsTheSameCarSavesTheVinAndDropsWhatItContradicts() = runTest {
        val watch = scannedInMoose()
        dongleMovesToTheTruck()
        watch.scanning.claim(moose)
        assertEquals(truckVin, car(moose).vin)
        assertEquals(CarDetails.None, car(moose).told)
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
    }

    @Test
    fun aCarThatTookAnotherCarsVinGivesItBackWhenTheUserAddsThatCar() = runTest {
        val watch = scannedInMoose()
        mooseTookTheTrucksVin(scanned = at(900))
        val drives = DriveBook(driveFiles)
        listOf(100L, 1_000L).forEach { drives.save(RecordedDrive(moose, at(it), at(it + 60), emptyMap(), emptyList())) }
        dongleMovesToTheTruck()
        assertEquals(moose, assertIs<ScanState.NewCar>(watch.scanning.state.value).clashes?.id)
        watch.scanning.addCar("Truck")
        assertNull(car(moose).vin)
        assertNull(car(moose).decode)
        assertEquals(listOf(codes("P0133")), storedCodes(moose))
        assertEquals(truckVin, car(CarId("new")).vin)
        assertEquals(setOf(codes("P0300"), codes("P0420")), storedCodes(CarId("new")).toSet())
        runCurrent()
        assertEquals(listOf(at(100)), drives.startTimes(moose))
        assertEquals(listOf(at(1_000)), drives.startTimes(CarId("new")))
    }

    @Test
    fun aCarThatTookAnotherCarsVinDoesNotTakeItsEngineAndHistory() = runTest {
        saved.update { it.add(moose, "Moose").tell(moose, toldJeep) }
        mooseTookTheTrucksVin(scanned = at(900))
        assertEquals(toldJeep, car(moose).details)
        assertNull(car(moose).buildFacts())
    }

    @Test
    fun aDriveInTheOtherCarIsNotSavedOnThePickedCar() = runTest {
        radio.replies = jeepAnswers + moving
        scannedInMoose()
        advanceTimeBy(10.minutes)
        val before = DriveBook(driveFiles).startTimes(moose)
        radio.replies = truckAnswers + moving
        radio.links.last().drop()
        advanceTimeBy(20.minutes)
        assertEquals(1, before.size)
        assertEquals(before, DriveBook(driveFiles).startTimes(moose))
    }

    @Test
    fun aCarOfTheGarageOnTheDongleIsNamedWhileAnotherIsPicked() = runTest {
        saved.update { it.add(truck, "Truck", truckVin) }
        val watch = scannedInMoose()
        dongleMovesToTheTruck()
        assertEquals(truck, watch.otherGarageCar.first()?.id)
        saved.update { it.select(truck) }
        assertNull(watch.otherGarageCar.first())
    }
}
