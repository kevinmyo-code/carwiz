package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ClearOnTheWrongCarTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val accord = CarId("accord")
    private val gti = CarId("gti")
    private val truck = CarId("truck")
    private val parkedWithACode = healthyCar + mapOf("03" to "43010301", "010D" to "410D00", "04" to "44")
    private val keyOff = listOf("0100", "0902", "03", "07", "0A", "0101").associateWith { "UNABLE TO CONNECT" }
    private val radio = FakeRadio().apply {
        replies = parkedWithACode + vinReply(civicVin)
        afterSent = mapOf("04" to mapOf("03" to "4300"))
    }
    private val callUp = MutableStateFlow(false)
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private fun TestScope.watch() = CarWatch(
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

    private suspend fun TestScope.inTheAccordWithTheGtiPicked(): CarWatch {
        saved.update { it.add(gti, "GTI", corollaVin).add(accord, "Accord", civicVin) }
        val watch = watch()
        watch.scanning.read(dongle, target = null)
        saved.update { it.select(gti) }
        return watch
    }

    private suspend fun TestScope.inAFriendsCarAfterACallAboutIt(friendsCar: Map<String, String>): CarWatch {
        saved.update { it.add(truck, "My truck") }
        val watch = watch()
        radio.replies = friendsCar
        callUp.value = true
        runCurrent()
        watch.callOnGuest()
        assertIs<ReadEnd.Looked>(watch.scanning.read(dongle, ScanUse.Guest(SinceClearedAsk.Skip)))
        watch.callOnOwnCar()
        return watch
    }

    private fun carAnswers(replies: Map<String, String>) {
        radio.links.last().replies = replies
    }

    private fun clearsSent() = radio.links.sumOf { link -> link.sent.count { it == "04" } }

    private suspend fun assertRefusedAsAnotherCar(clearing: CodeClearer, page: CarId) {
        assertEquals(ClearGate.Shut(ClearRefusal.AnotherCar), clearing.check(page))
        assertEquals(ClearRun.Refused(ClearRefusal.AnotherCar), clearing.clear(page))
        assertEquals(0, clearsSent())
    }

    @Test
    fun aClearIsRefusedWhenTheLinkReadAnotherSavedCarAndTheVinIsNotAnsweredNow() = runTest {
        val watch = inTheAccordWithTheGtiPicked()
        carAnswers(parkedWithACode)
        assertRefusedAsAnotherCar(watch.clearing, gti)
    }

    @Test
    fun aClearIsRefusedWhenTheLinkReadAnotherSavedCarAndTheVinAnswerIsCutShortNow() = runTest {
        val watch = inTheAccordWithTheGtiPicked()
        carAnswers(parkedWithACode + ("0902" to vinReply(civicVin).second.substringBeforeLast("\r")))
        assertRefusedAsAnotherCar(watch.clearing, gti)
    }

    @Test
    fun aClearIsStillRefusedAfterAScanThatDidNotReachTheOtherCar() = runTest {
        val watch = inTheAccordWithTheGtiPicked()
        carAnswers(parkedWithACode + keyOff)
        assertIs<ReadEnd.Failed>(watch.scanning.read(dongle, target = null))
        carAnswers(parkedWithACode)
        assertRefusedAsAnotherCar(watch.clearing, gti)
    }

    @Test
    fun aClearIsRefusedWhileTheAdapterIsStillInAFriendsCar() = runTest {
        val watch = inAFriendsCarAfterACallAboutIt(parkedWithACode + vinReply(corollaVin))
        assertRefusedAsAnotherCar(watch.clearing, truck)
    }

    @Test
    fun aClearIsRefusedWhileTheAdapterIsStillInAFriendsCarThatGivesNoVin() = runTest {
        val watch = inAFriendsCarAfterACallAboutIt(parkedWithACode)
        assertRefusedAsAnotherCar(watch.clearing, truck)
    }

    @Test
    fun aCarThatGivesNoVinIsClearedAfterTheAdapterMovesThereFromAnotherCar() = runTest {
        saved.update { it.add(truck, "My truck") }
        saved.update { it.add(accord, "Accord", civicVin) }
        val watch = watch()
        watch.scanning.read(dongle, target = null)
        saved.update { it.select(truck) }
        radio.replies = parkedWithACode
        radio.links.last().drop()
        advanceTimeBy(1.minutes)
        assertIs<ClearRun.Sent>(watch.clearing.clear(truck))
        assertEquals(listOf(ClearEnd.Cleared), saved.load().car(truck)!!.clears.map { it.end })
        assertEquals(1, clearsSent())
    }
}
