package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DongleMovesBetweenCarsTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val truck = CarId("truck")
    private val wagon = CarId("wagon")
    private val van = CarId("van")
    private val carWithNoVin = healthyCar + mapOf("0100" to "4100BFBFA813", "0902" to "NO DATA", "03" to P0133, "0105" to "410587", "010D" to "410D00")
    private val truckAnswers = carWithNoVin + vinReply(civicVin) + ("03" to P0420)
    private val truckWithADamagedVin = truckAnswers + ("0902" to vinReply(civicVin).second.substringBeforeLast("\r")) + ("03" to P0420_AND_P0301)
    private val moving = "010D" to "410D3C"
    private val keyOff = carWithNoVin + listOf("0100", "0902", "03", "07", "0A", "0101", "0105", "010D").associateWith { "UNABLE TO CONNECT" }
    private val radio = FakeRadio().apply { replies = truckAnswers }
    private val callUp = MutableStateFlow(false)
    private val driveFiles = MemoryDriveFiles()
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private fun TestScope.watch() = carWatch(radio, saved, callUp, driveFiles = driveFiles)

    private suspend fun TestScope.scannedInTheTruck(): CarWatch {
        saved.update { it.add(wagon, "Wagon").add(truck, "Truck", civicVin) }
        return watch().also { assertIs<ReadEnd.Filed>(it.scanning.read(dongle, target = truck)) }
    }

    private suspend fun TestScope.scannedInTheWagon(): CarWatch {
        saved.update { it.add(truck, "Truck", civicVin).add(wagon, "Wagon") }
        radio.replies = carWithNoVin
        return watch().also { assertIs<ReadEnd.Filed>(it.scanning.read(dongle, target = wagon)) }
    }

    private fun TestScope.dongleMovesTo(car: Map<String, String>) {
        radio.replies = car
        radio.links.last().drop()
        advanceTimeBy(1.minutes)
    }

    private suspend fun TestScope.aCallAboutAFriendsCar(watch: CarWatch, friendsCar: Map<String, String>) {
        callUp.value = true
        watch.callOnGuest()
        saved.update(Garage::selectAnotherCar)
        dongleMovesTo(friendsCar)
        assertIs<ReadEnd.Looked>(watch.scanning.read(dongle, ScanUse.Guest(SinceClearedAsk.Skip)))
        callUp.value = false
        runCurrent()
        saved.update(Garage::returnToOwnCar)
    }

    private fun carAnswers(vararg replies: Pair<String, String>) {
        radio.replies += replies
        radio.links.last().replies += replies
    }

    private fun TestScope.dongleIsPutAwayAndFoundAgain(watch: CarWatch) {
        watch.disconnect()
        runCurrent()
        radio.sightings = flowOf(dongle)
    }

    private suspend fun TestScope.scanNowOnThePageOf(car: CarId, watch: CarWatch): CodesStep {
        val page = watch.codesPage(car, backgroundScope)
        page.scan()
        advanceTimeBy(5.seconds)
        return page.step.value
    }

    private suspend fun storedCodes(car: CarId) = saved.load().car(car)!!.scans.map { it.reads.stored }

    private suspend fun drivesOf(car: CarId) = DriveBook(driveFiles).startTimes(car).size

    @Test
    fun aCarWithNoVinTakesItsScansOncePickedAfterACarThatGivesItsVin() = runTest {
        scannedInTheTruck()
        saved.update { it.select(wagon) }
        dongleMovesTo(carWithNoVin)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
        assertEquals(listOf(codes("P0420")), storedCodes(truck))
    }

    @Test
    fun aDriveRightAfterTheMoveIsSavedOnTheCarTheDongleMovedTo() = runTest {
        scannedInTheTruck()
        val before = drivesOf(truck)
        saved.update { it.select(wagon) }
        dongleMovesTo(carWithNoVin + moving)
        advanceTimeBy(20.minutes)
        assertEquals(1, drivesOf(wagon))
        assertEquals(before, drivesOf(truck))
    }

    @Test
    fun aDriveRightAfterTheTrucksIsItsOwnDriveOnTheCarTheDongleMovedTo() = runTest {
        radio.replies = truckAnswers + moving
        scannedInTheTruck()
        advanceTimeBy(10.minutes)
        saved.update { it.select(wagon) }
        dongleMovesTo(carWithNoVin + moving)
        advanceTimeBy(10.minutes)
        assertEquals(1, drivesOf(truck))
        assertEquals(1, drivesOf(wagon))
    }

    @Test
    fun aDriveInAnotherCarIsNotSavedOnTheTruckThatIsStillPicked() = runTest {
        radio.replies = truckAnswers + moving
        scannedInTheTruck()
        advanceTimeBy(10.minutes)
        dongleMovesTo(carWithNoVin + moving)
        advanceTimeBy(10.minutes)
        val drive = DriveBook(driveFiles).drives(truck, Instant.DISTANT_PAST, Instant.DISTANT_FUTURE).drives.single()
        assertTrue(drive.ended - drive.started < 12.minutes, "the truck's drive lasted ${drive.ended - drive.started}")
    }

    @Test
    fun aCarWithNoVinTakesItsScansAgainAfterACallAboutAFriendsCarWithNoVin() = runTest {
        aCallAboutAFriendsCar(scannedInTheWagon(), carWithNoVin + ("03" to P0420))
        dongleMovesTo(carWithNoVin + ("03" to P0133_AND_P0301))
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), storedCodes(wagon))
    }

    @Test
    fun aCarWithNoVinTakesItsScansAgainAfterACallAboutAFriendsCarThatGivesItsVin() = runTest {
        aCallAboutAFriendsCar(scannedInTheWagon(), carWithNoVin + vinReply(corollaVin) + ("03" to P0420))
        dongleMovesTo(carWithNoVin + ("03" to P0133_AND_P0301))
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), storedCodes(wagon))
    }

    @Test
    fun aFriendsCarWithNoVinStaysOutWhileTheDongleStaysInIt() = runTest {
        aCallAboutAFriendsCar(scannedInTheWagon(), carWithNoVin + ("03" to P0420))
        advanceTimeBy(12.minutes)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun theCarPickedLastTakesTheScansWhenNeitherCarGivesItsVin() = runTest {
        scannedInTheWagon()
        saved.update { it.add(van, "Van") }
        dongleMovesTo(carWithNoVin + ("03" to P0420))
        assertEquals(listOf(codes("P0420")), storedCodes(van))
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun aCarWithNoVinKeepsItsScansWhileACarThatGivesItsVinIsPicked() = runTest {
        scannedInTheWagon()
        saved.update { it.select(truck) }
        dongleMovesTo(carWithNoVin + ("03" to P0133_AND_P0301))
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), storedCodes(wagon))
        assertEquals(emptyList(), storedCodes(truck))
    }

    @Test
    fun aScanFromACarsPageKeepsTheScansThereWhileTheDongleStaysInTheCar() = runTest {
        scannedInTheWagon()
        saved.update { it.add(van, "Van") }
        carAnswers("03" to P0133_AND_P0301)
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), storedCodes(wagon))
        assertEquals(emptyList(), storedCodes(van))
    }

    @Test
    fun aCallHearsWhichCarItIsSoonAfterTheKeyGoesOnInTheCarTheDongleMovedTo() = runTest {
        saved.update { it.add(van, "Van", corollaVin) }
        val watch = scannedInTheTruck()
        saved.update { it.select(van) }
        callUp.value = true
        dongleMovesTo(keyOff)
        assertEquals(AdapterPlace.NotReadYet, watch.adapterPlace())
        radio.links.last().replies = carWithNoVin + vinReply(corollaVin)
        advanceTimeBy(25.seconds)
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
        assertEquals(listOf(codes("P0133")), storedCodes(van))
    }

    @Test
    fun aDamagedVinAfterAnotherCarFilesNothingUntilAScanReadsTheVin() = runTest {
        scannedInTheTruck()
        saved.update { it.select(wagon) }
        dongleMovesTo(truckWithADamagedVin)
        assertEquals(emptyList(), storedCodes(wagon))
        assertEquals(listOf(codes("P0420")), storedCodes(truck))
        carAnswers(vinReply(civicVin))
        advanceTimeBy(6.minutes)
        assertEquals(emptyList(), storedCodes(wagon))
        assertEquals(listOf(codes("P0420"), codes("P0420", "P0301")), storedCodes(truck))
    }

    @Test
    fun aDamagedVinKeepsTheScansOnThePickedCarThatTheDongleWasLastIn() = runTest {
        scannedInTheTruck()
        dongleMovesTo(truckWithADamagedVin)
        assertEquals(listOf(codes("P0420"), codes("P0420", "P0301")), storedCodes(truck))
    }

    @Test
    fun oneDamagedVinDoesNotMakeACarOneThatGivesNoVin() = runTest {
        scannedInTheTruck()
        dongleMovesTo(truckWithADamagedVin)
        dongleMovesTo(carWithNoVin)
        assertEquals(listOf(codes("P0420"), codes("P0420", "P0301")), storedCodes(truck))
    }

    @Test
    fun oneUnansweredVinOnALinkThatGaveItDoesNotMakeACarOneThatGivesNoVin() = runTest {
        scannedInTheTruck()
        carAnswers("0902" to "NO DATA", "03" to P0420_AND_P0301)
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0420"), codes("P0420", "P0301")), storedCodes(truck))
        dongleMovesTo(carWithNoVin)
        assertEquals(2, storedCodes(truck).size)
    }

    @Test
    fun aDriveInACarWithNoVinIsSavedOnNoCarWhileAnotherCarIsPicked() = runTest {
        scannedInTheWagon()
        saved.update(Garage::selectAnotherCar)
        dongleMovesTo(carWithNoVin + moving)
        advanceTimeBy(20.minutes)
        assertEquals(0, drivesOf(wagon))
    }

    @Test
    fun scanNowOnThePageOfACarWithNoVinFilesThereWhileACarThatGivesItsVinIsPicked() = runTest {
        val watch = scannedInTheTruck()
        dongleMovesTo(carWithNoVin)
        assertEquals(CodesStep.Idle, scanNowOnThePageOf(wagon, watch))
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
        assertEquals(listOf(codes("P0420")), storedCodes(truck))
    }

    @Test
    fun scanNowOnTheRightPageCorrectsAScanFromTheWrongOneWhenNeitherCarGivesItsVin() = runTest {
        val watch = scannedInTheWagon()
        saved.update { it.add(van, "Van") }
        carAnswers("03" to P0133_AND_P0301)
        assertEquals(CodesStep.Idle, scanNowOnThePageOf(van, watch))
        assertEquals(listOf(codes("P0133", "P0301")), storedCodes(van))
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun scanNowOnThePageOfACarThatIsNotPickedAsksBeforeItGivesThatCarTheVinItReads() = runTest {
        val watch = scannedInTheWagon()
        saved.update { it.add(van, "Van").select(wagon) }
        dongleMovesTo(keyOff)
        radio.links.last().replies = carWithNoVin + vinReply(corollaVin) + ("03" to P0420)
        assertEquals(CodesStep.ScanFailed(ScanMiss.AnotherCar), scanNowOnThePageOf(van, watch))
        assertEquals(null, saved.load().car(van)!!.vin)
        watch.scanning.claim(van)
        assertEquals(corollaVin, saved.load().car(van)!!.vin)
        assertEquals(listOf(codes("P0420")), storedCodes(van))
        assertEquals(null, saved.load().car(wagon)!!.vin)
    }

    @Test
    fun scanNowOnACarsPageAnswersTheNewCarSheetThatWasDismissed() = runTest {
        saved.update { it.add(wagon, "Wagon") }
        radio.replies = carWithNoVin
        val watch = watch()
        assertIs<ReadEnd.Unfiled>(watch.scanning.read(dongle, target = null))
        watch.scanning.dismiss()
        assertEquals(CodesStep.Idle, scanNowOnThePageOf(wagon, watch))
        carAnswers("03" to P0133_AND_P0301)
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), storedCodes(wagon))
    }

    @Test
    fun aDismissedNewCarSheetHoldsTheScansBackOnlyUntilTheLinkDrops() = runTest {
        saved.update { it.add(wagon, "Wagon") }
        radio.replies = carWithNoVin
        val watch = watch()
        assertIs<ReadEnd.Unfiled>(watch.scanning.read(dongle, target = null))
        watch.scanning.dismiss()
        advanceTimeBy(6.minutes)
        assertEquals(emptyList(), storedCodes(wagon))
        dongleMovesTo(carWithNoVin)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun aCallThatConnectsReadsTheCarWithNoVinThatTheDongleIsInAndNotThePickedCar() = runTest {
        val watch = scannedInTheWagon()
        saved.update { it.select(truck) }
        dongleMovesTo(carWithNoVin)
        assertEquals(wagon, assertIs<GuidedStep.FirstRead>(watch.guided.connect(within = 8.seconds)).car)
        assertEquals(emptyList(), storedCodes(truck))
    }

    @Test
    fun aCallThatConnectsBeforeTheFirstScanReadsTheCarWithNoVinAndNotThePickedCar() = runTest {
        val watch = scannedInTheWagon()
        saved.update { it.select(truck) }
        dongleIsPutAwayAndFoundAgain(watch)
        assertEquals(wagon, assertIs<GuidedStep.FirstRead>(watch.guided.connect(within = 30.seconds)).car)
        assertEquals(emptyList(), storedCodes(truck))
    }

    @Test
    fun aCallThatConnectsBeforeTheFirstScanAsksWhichCarItIsWhenThePickedCarGivesItsVinAndThisOneDoesNot() = runTest {
        val watch = scannedInTheTruck()
        radio.replies = carWithNoVin
        dongleIsPutAwayAndFoundAgain(watch)
        assertIs<GuidedStep.NeedsName>(watch.guided.connect(within = 30.seconds))
        assertEquals(listOf(codes("P0420")), storedCodes(truck))
    }

    @Test
    fun aCallThatConnectsReadsThePickedCarWhoseTypedVinNoScanHasRead() = runTest {
        saved.update { it.add(wagon, "Wagon", corollaVin) }
        radio.replies = carWithNoVin
        val watch = watch()
        watch.use(dongle)
        assertEquals(wagon, assertIs<GuidedStep.FirstRead>(watch.guided.connect(within = 8.seconds)).car)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun aCallThatConnectsAsksWhichCarItIsWhenThePickedCarGivesItsVinAndThisOneDoesNot() = runTest {
        val watch = scannedInTheTruck()
        dongleMovesTo(carWithNoVin)
        assertIs<GuidedStep.NeedsName>(watch.guided.connect(within = 8.seconds))
        assertEquals(listOf(codes("P0420")), storedCodes(truck))
    }

    private companion object {
        const val P0133 = "43010133"
        const val P0420 = "43010420"
        const val P0133_AND_P0301 = "430201330301"
        const val P0420_AND_P0301 = "430204200301"
    }
}
