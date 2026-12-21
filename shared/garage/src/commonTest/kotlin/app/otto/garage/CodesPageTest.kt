package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CodesPageTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val civic = CarId("civic")
    private val corolla = CarId("corolla")
    private val radio = FakeRadio().apply {
        replies = healthyCar + vinReply(civicVin) + mapOf("03" to "43010133", "010D" to "410D00", "04" to "44")
        afterSent = mapOf("04" to mapOf("03" to "4300"))
    }
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val p0133 = listOf(DtcCode.parse("P0133")!!)

    private suspend fun TestScope.page(shown: CarId = civic, connected: Boolean = true): CodesPage {
        saved.update { it.add(corolla, "Corolla", corollaVin).add(civic, "Civic", civicVin) }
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
        return watch.codesPage(shown, backgroundScope)
    }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private suspend fun car(id: CarId = civic): SavedCar = saved.load().car(id)!!

    private fun TestScope.settled(page: CodesPage): CodesStep {
        runCurrent()
        return page.step.value
    }

    @Test
    fun aScanNowFilesItsReadOnTheShownCarEvenWhenNothingChanged() = runTest {
        val page = page()
        val scansBefore = car().scans.size
        advanceTimeBy(1.minutes)
        page.scan()
        assertEquals(CodesStep.Idle, settled(page))
        assertEquals(scansBefore + 1, car().scans.size)
        assertEquals(testScheduler.currentTime, car().scans.last().at.toEpochMilliseconds())
    }

    @Test
    fun aScanNowWithNoAdapterSaysSoAndReadsNothing() = runTest {
        val page = page(connected = false)
        page.scan()
        assertEquals(CodesStep.ScanFailed(ScanMiss.NoAdapter), settled(page))
        assertEquals(0, radio.links.size)
    }

    @Test
    fun aScanThatReadsAnotherGarageCarLeavesTheShownCarAsItWas() = runTest {
        val page = page(shown = corolla)
        val scansBefore = car(corolla).scans
        page.scan()
        assertEquals(CodesStep.ScanFailed(ScanMiss.AnotherCar), settled(page))
        assertEquals(scansBefore, car(corolla).scans)
    }

    @Test
    fun askingToClearNamesTheStoredCodesAndSendsNothing() = runTest {
        val page = page()
        page.askToClear()
        assertEquals(CodesStep.Asking(p0133), settled(page))
        assertEquals(0, sent("04"))
    }

    @Test
    fun aConfirmedClearEndsWithTheRecordedClear() = runTest {
        val page = page()
        page.askToClear()
        settled(page)
        page.confirm()
        val ended = settled(page) as CodesStep.Ended
        assertEquals(ClearEnd.Cleared, ended.clear.end)
        assertEquals(listOf(ended.clear), car().clears)
        assertEquals(1, sent("04"))
    }

    @Test
    fun cancellingTheAskSendsNothing() = runTest {
        val page = page()
        page.askToClear()
        settled(page)
        page.cancel()
        page.confirm()
        assertEquals(CodesStep.Idle, settled(page))
        assertEquals(0, sent("04"))
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aCarThatIsNotTheSelectedOneIsNeverCleared() = runTest {
        val page = page(shown = corolla)
        page.askToClear()
        assertEquals(CodesStep.Refused(ClearRefusal.NoCar), settled(page))
        assertEquals(0, sent("04"))
    }

    @Test
    fun aConfirmAfterTheSelectedCarChangedIsRefusedAndSendsNothing() = runTest {
        val page = page()
        page.askToClear()
        settled(page)
        saved.update { it.select(corolla) }
        page.confirm()
        assertEquals(CodesStep.Refused(ClearRefusal.NoCar), settled(page))
        assertEquals(0, sent("04"))
        assertEquals(emptyList(), car().clears)
    }

    @Test
    fun aMovingCarIsRefusedAtTheAsk() = runTest {
        radio.replies += "010D" to "410D32"
        val page = page()
        page.askToClear()
        assertEquals(CodesStep.Refused(ClearRefusal.Moving), settled(page))
    }

    @Test
    fun tapsWhileTheClearRunsAreIgnored() = runTest {
        val page = page()
        page.askToClear()
        settled(page)
        page.confirm()
        page.confirm()
        page.scan()
        page.askToClear()
        assertEquals(CodesStep.Clearing, page.step.value)
        settled(page)
        assertEquals(1, sent("04"))
        assertEquals(1, car().clears.size)
    }

    @Test
    fun aConfirmWithNoAskIsIgnored() = runTest {
        val page = page()
        page.confirm()
        assertEquals(CodesStep.Idle, settled(page))
        assertEquals(0, sent("04"))
    }
}
