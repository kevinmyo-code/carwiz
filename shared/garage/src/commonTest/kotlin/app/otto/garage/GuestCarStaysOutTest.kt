package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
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
    private val friendsCar = healthyCar + vinReply(corollaVin) + ("03" to "43010300")
    private val truckWithNoVin = healthyCar + ("03" to "43010133")
    private val truckThatGivesItsVin = truckWithNoVin + vinReply(civicVin)
    private val radio = FakeRadio().apply { replies = friendsCar }
    private val callUp = MutableStateFlow(true)
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun TestScope.watchWithATruckAddedByHand(): CarWatch {
        saved.update { it.add(truck, "My truck") }
        val watch = CarWatch(
            backgroundScope,
            radio,
            saved,
            SavedHold(MemoryFile()),
            foreground = MutableStateFlow(true),
            appShown = MutableStateFlow(false),
            callUp = callUp,
            now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(MemoryDriveFiles()),
        )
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

    private suspend fun savedOnTheTruck() = saved.load().car(truck)!!.let { it.vin to it.scans.map { scan -> scan.reads.stored } }

    private val nothing = null to emptyList<Nothing>()

    @Test
    fun aFriendsCarStillOnTheAdapterIsNotSavedAfterTheCallMovesBack() = runTest {
        friendsCarReadInTheCall().callMovesBackToTheTruck()
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOnTheTruck())
    }

    @Test
    fun aFriendsCarStillOnTheAdapterIsNotSavedAfterTheUserHangsUpAndPicksTheTruck() = runTest {
        friendsCarReadInTheCall()
        callUp.value = false
        runCurrent()
        saved.update { it.select(truck) }
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOnTheTruck())
    }

    @Test
    fun aFriendsCarIsNotSavedWhenTheLinkDropsAndComesBackInIt() = runTest {
        friendsCarReadInTheCall().callMovesBackToTheTruck()
        dongleComesBackIn(friendsCar)
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOnTheTruck())
    }

    @Test
    fun aFriendsCarReadOnlyByATimedScanInTheCallIsNotSavedAfterTheCallMovesBack() = runTest {
        val watch = watchWithATruckAddedByHand()
        watch.callMovesToTheFriendsCar()
        watch.use(dongle)
        watch.callMovesBackToTheTruck()
        advanceTimeBy(6.minutes)
        assertEquals(nothing, savedOnTheTruck())
    }

    @Test
    fun connectingForTheTruckWhileTheLinkStillReadsTheFriendsCarAsksWhichCarItIs() = runTest {
        val watch = friendsCarReadInTheCall()
        watch.callMovesBackToTheTruck()
        assertIs<GuidedStep.NeedsName>(watch.guided.connect(within = 8.seconds))
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertEquals(nothing, savedOnTheTruck())
    }

    @Test
    fun theTruckGetsItsOwnVinOnceTheAdapterIsBackInIt() = runTest {
        friendsCarReadInTheCall().callMovesBackToTheTruck()
        dongleComesBackIn(truckThatGivesItsVin)
        assertEquals(civicVin to listOf(codes("P0133")), savedOnTheTruck())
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
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), savedOnTheTruck().second)
    }
}
