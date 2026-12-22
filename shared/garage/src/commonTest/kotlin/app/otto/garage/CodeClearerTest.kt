package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CodeClearerTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val civic = CarId("civic")
    private val radio = FakeRadio().apply {
        replies = healthyCar + vinReply(civicVin) + mapOf("03" to "43010133", "010D" to "410D00", "04" to "44")
        afterSent = mapOf("04" to mapOf("03" to "4300"))
    }
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun TestScope.watch(connected: Boolean = true, vin: Vin = civicVin): CarWatch {
        saved.update { it.add(civic, "Civic", vin) }
        val watch = CarWatch(
            backgroundScope,
            radio,
            saved,
            SavedHold(MemoryFile()),
            foreground = MutableStateFlow(true),
            appShown = MutableStateFlow(false),
            callUp = MutableStateFlow(false),
            now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(MemoryDriveFiles()),
        )
        if (connected) watch.scanning.read(obdLink, target = null)
        return watch
    }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private suspend fun car(): SavedCar = saved.load().car(civic)!!

    private val p0133 = listOf(DtcCode.parse("P0133")!!)

    @Test
    fun aParkedCarWithAStoredCodeIsOpenToAClearAndNothingIsSentYet() = runTest {
        assertEquals(ClearGate.Open(p0133), watch().clearing.check())
        assertEquals(0, sent("04"))
    }

    @Test
    fun aClearThatTheReReadConfirmsIsRecordedAndTheGarageShowsNoCodes() = runTest {
        val clear = (watch().clearing.clear() as ClearRun.Sent).clear
        assertEquals(CodeClear(clear.at, p0133, ClearEnd.Cleared, null), clear)
        assertEquals(listOf(clear), car().clears)
        assertEquals(codes(), car().scans.last().reads.stored)
        assertEquals(1, sent("04"))
    }

    @Test
    fun aCodeStillStoredAfterTheClearCameBack() = runTest {
        radio.afterSent = emptyMap()
        val run = watch().clearing.clear() as ClearRun.Sent
        assertEquals(ClearEnd.CameBack(p0133), run.clear.end)
        assertEquals(codes("P0133"), car().scans.last().reads.stored)
    }

    @Test
    fun aClearTheCarTurnsDownIsRefusedAndNotFiled() = runTest {
        radio.replies += "04" to "7F0422"
        radio.afterSent = emptyMap()
        assertEquals(ClearRun.Refused(ClearRefusal.CarRefused), watch().clearing.clear())
        assertEquals(1, sent("04"))
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aClearThatOneComputerRefusesIsNotFiledEvenWhenAnotherAcksIt() = runTest {
        radio.replies += "04" to "7F0422\r44"
        radio.afterSent = emptyMap()
        assertEquals(ClearRun.Refused(ClearRefusal.CarRefused), watch().clearing.clear())
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aRefusedClearWhoseReReadFailsIsNotFiled() = runTest {
        radio.replies += "04" to "7F0422"
        radio.afterSent = mapOf("04" to mapOf("03" to "NO DATA"))
        assertEquals(ClearRun.Refused(ClearRefusal.CarRefused), watch().clearing.clear())
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aClearWhoseAnswerIsLostButWhoseReReadFindsNothingIsCleared() = runTest {
        radio.replies += "04" to "NO DATA"
        val run = watch().clearing.clear() as ClearRun.Sent
        assertEquals(ClearEnd.Cleared, run.clear.end)
    }

    @Test
    fun aReReadThatFailsLeavesTheClearUnconfirmedAndStillRecorded() = runTest {
        radio.afterSent = mapOf("04" to mapOf("03" to "NO DATA"))
        val run = watch().clearing.clear() as ClearRun.Sent
        assertEquals(ClearEnd.Unconfirmed, run.clear.end)
        assertEquals(listOf(run.clear), car().clears)
    }

    @Test
    fun aClearIsNotConfirmedWhileTheEnginesAnswerIsDamagedAndAnotherComputerHasNoCodes() = runTest {
        radio.replies += "0101" to "410184076500"
        val ends = listOf("00A\r0:430401330420\r4300", "7F0378\r4300").associateWith { damaged ->
            radio.afterSent = mapOf("04" to mapOf("03" to damaged))
            (watch().clearing.clear() as ClearRun.Sent).clear.end
        }
        assertEquals(ends.mapValues { ClearEnd.Unconfirmed }, ends)
    }

    @Test
    fun aScanThatStartsDuringTheSpeedReadDoesNotPushTheClearIntoTheDrive() = runTest {
        radio.slowReplies = SlowReplies(backgroundScope, listOf("0902", "03", "07", "0A", "0101", "010D", "04").associateWith { 300.milliseconds })
        val watch = watch()
        delay(8.seconds)
        val link = radio.links.last()
        val sentBefore = link.sent.size
        val clear = async { watch.clearing.clear() }
        while ("010D" !in link.sent.drop(sentBefore)) delay(10.milliseconds)
        launch { watch.scanNow(civic) }
        delay(2.seconds)
        val sentWhileParked = link.sent.toList()
        link.replies += "010D" to "410D28"
        assertIs<ClearRun.Sent>(clear.await())
        assertEquals(1, sentWhileParked.count { it == "04" })
    }

    @Test
    fun aLinkThatClosesBeforeTheClearIsSentIsRefusedAndNotFiled() = runTest {
        val watch = watch()
        radio.links.last().dropsOn = "010D"
        assertEquals(ClearRun.Refused(ClearRefusal.NotAnswering), watch.clearing.clear())
        assertEquals(0, sent("04"))
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aLinkThatClosesOnTheClearLeavesItUnconfirmedAndStillRecorded() = runTest {
        val watch = watch()
        radio.links.last().dropsOn = "04"
        val run = watch.clearing.clear() as ClearRun.Sent
        assertEquals(ClearEnd.Unconfirmed, run.clear.end)
        assertEquals(listOf(run.clear), car().clears)
    }

    @Test
    fun aMovingCarIsRefusedAndNothingIsSent() = runTest {
        radio.replies += "010D" to "410D32"
        assertEquals(ClearRun.Refused(ClearRefusal.Moving), watch().clearing.clear())
        assertEquals(0, sent("04"))
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aSpeedTheCarDoesNotGiveIsNotParked() = runTest {
        radio.replies += "010D" to "NO DATA"
        assertEquals(ClearRun.Refused(ClearRefusal.SpeedUnknown), watch().clearing.clear())
        assertEquals(0, sent("04"))
    }

    @Test
    fun aCarWithNothingStoredIsNeverSentAClear() = runTest {
        radio.replies += "03" to "4300"
        val watch = watch()
        assertEquals(ClearGate.Shut(ClearRefusal.NothingStored), watch.clearing.check())
        assertEquals(ClearRun.Refused(ClearRefusal.NothingStored), watch.clearing.clear())
        assertEquals(0, sent("04"))
    }

    @Test
    fun anAdapterInAnotherCarIsRefused() = runTest {
        assertEquals(ClearRun.Refused(ClearRefusal.AnotherCar), watch(vin = corollaVin).clearing.clear())
        assertEquals(0, sent("04"))
    }

    @Test
    fun withNoAdapterNothingIsRead() = runTest {
        assertEquals(ClearRun.Refused(ClearRefusal.NoAdapter), watch(connected = false).clearing.clear())
        assertFalse(radio.links.isNotEmpty() && sent("03") > 0)
    }
}
