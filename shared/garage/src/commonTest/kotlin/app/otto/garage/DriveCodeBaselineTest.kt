package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class DriveCodeBaselineTest : WatchedDriveTest() {
    private val jeep = CarId("jeep")
    private val truck = CarId("truck")
    private val noVin = "0902" to "NO DATA"

    @Test
    fun aCodeTheCarAlreadyHadRaisesNothing() = runTest {
        carSays(misfireStored)
        connectedWatch()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aNewCodeWhileDrivingRaisesOneAlert() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(misfireStored)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCarThatNeverAnswersForPendingCodesStillRaisesANewStoredCode() = runTest {
        carSays("07" to "NO DATA")
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(misfireStored)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCodeSetDuringAPauseLongerThanFiveMinutesAlertsInTheNextTrip() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes + 1.seconds)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        carSays(misfireStored)
        foreground.value = true
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCodeThatClearsAndComesBackInALaterTripRaisesAnAlert() = runTest {
        carSays(misfireStored)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays("03" to "4300")
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        carSays(misfireStored)
        foreground.value = true
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aDamagedReadAtTheEndOfATripDoesNotMakeAnOldCodeNew() = runTest {
        carSays(misfireStored, "0101" to "410181076500")
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays("03" to "7F0378\r4300")
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        carSays(misfireStored)
        foreground.value = true
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aCodeThePaceHeldBackAtTheEndOfATripRaisesAnAlertInTheNext() = runTest {
        carSays(coolantAt116)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(coolantAt95, misfireStored)
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        foreground.value = true
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating, storedCode("P0301")), alerts)
    }

    @Test
    fun aCodeSetWhileTheAdapterWasAwayAlertsInTheNextDriveOfTheSameCar() = runTest {
        carSays(vinReply(corollaVin))
        val watch = backAfterALongAway { carSays(misfireStored) }
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCarWhoseVinIsNotReadKeepsTheCodesItHadAcrossALongAway() = runTest {
        val watch = backAfterALongAway { carSays(misfireStored) }
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun anAdapterMovedToAnotherCarRaisesNothingForTheCodesThatCarHad() = runTest {
        carSays(vinReply(corollaVin))
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(vinReply(civicVin), misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun anotherCarSwitchedOnAfterTheAdapterIsPluggedInRaisesNothingForItsCodes() = runTest {
        carSays(vinReply(corollaVin))
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(*carAsleep)
        testScheduler.advanceTimeBy(1.minutes)
        carSays(*carAwake, vinReply(civicVin), misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun anotherCarsCodesDoNotBecomeTheCodesTheFirstCarHad() = runTest {
        carSays(vinReply(corollaVin))
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(vinReply(civicVin), misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
        movedTo(vinReply(corollaVin))
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCarWithNoVinRaisesNothingForItsCodesAfterACarThatGivesItsVin() = runTest {
        carSays(vinReply(corollaVin))
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(noVin, misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aCarThatGivesItsVinRaisesNothingForItsCodesAfterACarWithNoVin() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(vinReply(corollaVin), misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aCodeSetInACarWithNoVinWhileTheAdapterWasInAnotherCarAlertsOnceItIsBack() = runTest {
        garage.update { it.add(truck, "Truck", corollaVin).add(jeep, "Jeep") }
        watch().scanning.read(obdLink, target = jeep)
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(vinReply(corollaVin))
        testScheduler.advanceTimeBy(3.minutes)
        movedTo(noVin, misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aVinReadLateAfterAReconnectRaisesNothingForOldCodesAndStillAlertsForANewOne() = runTest {
        carSays(vinReply(corollaVin), misfireStored)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(noVin)
        testScheduler.advanceTimeBy(30.seconds)
        carSays(vinReply(corollaVin))
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
        carSays("03" to "430203010420")
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0420")), alerts)
    }

    @Test
    fun aCarFoundWhileItIsOffIsStillAskedForItsVinOnceItIsOn() = runTest {
        carSays(vinReply(corollaVin))
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(*carAsleep, bothBanksSupported)
        testScheduler.advanceTimeBy(4.minutes)
        carSays(*carAwake, vinReply(civicVin), misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aCodeSetBeforeTheCarIsSwitchedOnAlertsAfterAReconnectToTheSleepingCar() = runTest {
        carSays(vinReply(corollaVin))
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        movedTo(*carAsleep)
        testScheduler.advanceTimeBy(4.minutes)
        carSays(*carAwake, vinReply(corollaVin), misfireStored)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCarThatGivesNoVinIsAskedForItThreeTimesInEachConnection() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(3, vinAsksOfTheDrive())
        radio.links.last().drop()
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(6, vinAsksOfTheDrive())
    }

    @Test
    fun aCarThatGaveItsVinIsNotAskedForItAgainInThatConnection() = runTest {
        carSays(vinReply(corollaVin), parked)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(30.minutes)
        carSays(*carAwake, vinReply(corollaVin), parked)
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(1, vinAsksOfTheDrive())
    }

    private fun vinAsksOfTheDrive() = sent("0902") - vinAsksOfTheScans()

    private fun vinAsksOfTheScans() = sent("0A")

    private suspend fun TestScope.backAfterALongAway(whileAway: () -> Unit): CarWatch {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(90.seconds)
        whileAway()
        radio.refuse = null
        testScheduler.advanceTimeBy(3.minutes)
        return watch
    }

    private fun movedTo(vararg replies: Pair<String, String>) {
        carSays(*replies)
        radio.links.last().drop()
    }

    @Test
    fun anotherAdapterStartsANewTrip() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(misfireStored)
        watch.scanning.dismiss()
        watch.scanning.read(vgate, target = null)
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Connected(vgate), watch.state.value)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aLinkThatFallsAsleepStopsTheReadsAndACodeSetMeanwhileAlertsInTheNextDrive() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(15.minutes)
        assertEquals(LinkState.Asleep(obdLink), watch.state.value)
        val reads = sent("0105")
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(reads, sent("0105"))
        radio.refuse = null
        carSays(misfireStored)
        watch.scanning.dismiss()
        watch.scanning.read(obdLink, target = null)
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertTrue(radio.links.last().sent.count { it == "03" } > 1)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }
}
