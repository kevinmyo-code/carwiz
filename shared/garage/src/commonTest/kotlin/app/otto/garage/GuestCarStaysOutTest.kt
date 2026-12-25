package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class GuestCarStaysOutTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val truck = CarId("truck")
    private val bought = CarId("bought")
    private val friendsCar = healthyCar + vinReply(corollaVin) + ("03" to "43010300")
    private val truckWithNoVin = healthyCar + ("03" to "43010133")
    private val truckThatGivesItsVin = truckWithNoVin + vinReply(civicVin)
    private val radio = FakeRadio().apply { replies = friendsCar }
    private val callUp = MutableStateFlow(true)
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun TestScope.watchWithATruckAddedByHand(): CarWatch {
        saved.update { it.add(truck, "My truck") }
        val watch = carWatch(radio, saved, callUp)
        runCurrent()
        return watch
    }

    private suspend fun CarWatch.callMovesToTheFriendsCar() {
        callOnGuest()
        saved.update(Garage::selectAnotherCar)
    }

    private suspend fun CarWatch.callMovesBackToTheTruck() {
        callOnOwnCar()
        saved.update(Garage::returnToOwnCar)
    }

    private suspend fun TestScope.friendsCarReadInTheCall(): CarWatch {
        val watch = watchWithATruckAddedByHand()
        watch.callMovesToTheFriendsCar()
        assertIs<ReadEnd.Looked>(watch.scanning.read(dongle, ScanUse.Guest(SinceClearedAsk.Skip)))
        return watch
    }

    private suspend fun TestScope.dongleComesBackIn(car: Map<String, String>) {
        radio.replies = car
        radio.links.last().drop()
        advanceTimeBy(1.minutes)
    }

    private suspend fun savedOn(car: CarId) = saved.load().car(car)!!.let { it.vin to it.scans.map { scan -> scan.reads.stored } }

    private suspend fun TestScope.scanNowOnThePageOf(car: CarId, watch: CarWatch): CodesStep {
        val page = watch.codesPage(car, backgroundScope)
        page.scan()
        advanceTimeBy(5.seconds)
        return page.step.value
    }

    private val nothing = null to emptyList<Nothing>()

    @Test
    fun aFriendsCarWithNoVinThatWasReadWithTheKeyOffIsNotSavedAfterTheCallMovesBack() = runTest {
        val friendsCarWithNoVin = truckWithNoVin
        val watch = watchWithATruckAddedByHand()
        watch.callMovesToTheFriendsCar()
        radio.replies = friendsCarWithNoVin + listOf("0100", "0902", "03", "07", "0A", "0101").associateWith { "UNABLE TO CONNECT" }
        assertIs<ReadEnd.Failed>(watch.scanning.read(dongle, ScanUse.Guest(SinceClearedAsk.Skip)))
        radio.replies = friendsCarWithNoVin
        radio.links.last().replies = friendsCarWithNoVin
        watch.callMovesBackToTheTruck()
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun aFriendsCarStillOnTheAdapterIsNotSavedAfterTheCallMovesBack() = runTest {
        friendsCarReadInTheCall().callMovesBackToTheTruck()
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun aFriendsCarStillOnTheAdapterIsNotSavedAfterTheUserHangsUpAndPicksTheTruck() = runTest {
        friendsCarReadInTheCall()
        callUp.value = false
        runCurrent()
        saved.update { it.select(truck) }
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun aFriendsCarIsNotSavedWhenTheLinkDropsAndComesBackInIt() = runTest {
        friendsCarReadInTheCall().callMovesBackToTheTruck()
        dongleComesBackIn(friendsCar)
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun aFriendsCarReadOnlyByATimedScanInTheCallIsNotSavedAfterTheCallMovesBack() = runTest {
        val watch = watchWithATruckAddedByHand()
        watch.callMovesToTheFriendsCar()
        watch.use(dongle)
        watch.callMovesBackToTheTruck()
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun connectingForTheTruckWhileTheLinkStillReadsTheFriendsCarAsksWhichCarItIs() = runTest {
        val watch = friendsCarReadInTheCall()
        watch.callMovesBackToTheTruck()
        assertIs<GuidedStep.NeedsName>(watch.guided.connect(within = 8.seconds))
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun theTruckGetsItsOwnVinOnceTheAdapterIsBackInIt() = runTest {
        val watch = friendsCarReadInTheCall()
        watch.callMovesBackToTheTruck()
        dongleComesBackIn(truckThatGivesItsVin)
        assertEquals(nothing, savedOn(truck))
        watch.scanning.claim(truck)
        assertEquals(civicVin to listOf(codes("P0133")), savedOn(truck))
    }

    @Test
    fun scanNowOnTheTrucksPageWithTheAdapterInTheFriendsCarAsksWhichCarItIsAndSavesNothing() = runTest {
        val watch = friendsCarReadInTheCall()
        watch.callMovesBackToTheTruck()
        assertEquals(CodesStep.ScanFailed(ScanMiss.AnotherCar), scanNowOnThePageOf(truck, watch))
        assertEquals(corollaVin, assertIs<ScanState.NewCar>(watch.scanning.state.value).vin)
        assertEquals(nothing, savedOn(truck))
    }

    @Test
    fun aFriendsCarThatTheUserBoughtTakesItsScansOnceTheUserSaysWhichCarItIs() = runTest {
        val watch = friendsCarReadInTheCall()
        watch.callMovesBackToTheTruck()
        dongleComesBackIn(truckThatGivesItsVin)
        watch.scanning.claim(truck)
        saved.update { it.add(bought, "The car I bought") }
        dongleComesBackIn(friendsCar)
        scanNowOnThePageOf(bought, watch)
        watch.scanning.claim(bought)
        assertEquals(corollaVin to listOf(codes("P0300")), savedOn(bought))
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
        radio.links.last().replies += "03" to "4300"
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0300"), codes()), savedOn(bought).second)
    }

    @Test
    fun aLinkThatDropsInACallAboutACarThatWasNeverReadLeavesTheTrucksScansComing() = runTest {
        radio.replies = truckWithNoVin
        val watch = watchWithATruckAddedByHand()
        watch.scanning.read(dongle, target = truck)
        watch.callMovesToTheFriendsCar()
        dongleComesBackIn(truckWithNoVin)
        watch.callMovesBackToTheTruck()
        radio.links.last().replies += "03" to "430201330301"
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), savedOn(truck).second)
    }

    @Test
    fun aCallAboutAnotherCarThatWasNeverReadLeavesTheTrucksScansComing() = runTest {
        radio.replies = truckWithNoVin
        val watch = watchWithATruckAddedByHand()
        watch.scanning.read(dongle, target = truck)
        watch.callMovesToTheFriendsCar()
        advanceTimeBy(6.minutes)
        watch.callMovesBackToTheTruck()
        radio.links.last().let { it.replies += "03" to "430201330301" }
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), savedOn(truck).second)
    }
}
