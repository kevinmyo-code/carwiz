package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class GuidedConnectTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val speaker = NearbyAdapter("00:22", "Kitchen speaker")
    private val gti = CarId("gti")
    private val accord = CarId("accord")
    private val wagon = CarId("wagon")
    private val p0301 = listOf(ActiveCode(DtcCode.parse("P0301")!!, setOf(CodeKind.Stored)))
    private val radio = FakeRadio()
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun TestScope.watch(withCar: Boolean = true, radio: AdapterRadio = this@GuidedConnectTest.radio): CarWatch {
        if (withCar) saved.update { it.add(gti, "GTI") }
        return CarWatch(
            backgroundScope,
            radio,
            saved,
            SavedHold(MemoryFile()),
            MutableStateFlow(true),
            appShown = flowOf(false),
            callUp = flowOf(true),
            now = { at(1_000) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(MemoryDriveFiles()),
        )
    }

    private fun seen(vararg adapters: Pair<Long, NearbyAdapter>) = flow {
        adapters.forEach { (afterSeconds, adapter) ->
            delay(afterSeconds.seconds)
            emit(adapter)
        }
        awaitCancellation()
    }

    @Test
    fun aLikelyAdapterIsReadAsSoonAsItIsSeenAndTheFirstReadIsFiledOnTheSelectedCar() = runTest {
        radio.sightings = seen(1L to speaker, 2L to obdLink)
        radio.replies = healthyCar + ("03" to "43010133")
        val step = watch().guided.connect(within = 8.seconds)
        assertEquals(GuidedStep.FirstRead(obdLink, listOf(ActiveCode(DtcCode.parse("P0133")!!, setOf(CodeKind.Stored))), gti), step)
        assertEquals(listOf(obdLink), radio.connected)
        assertEquals(1, saved.load().car(gti)!!.scans.size)
        assertTrue(testScheduler.currentTime < 8_000, "${testScheduler.currentTime}")
    }

    @Test
    fun withAnotherCarPickedAReadWithNoVinFilesNothingOnTheCarAnotherCarReturnsTo() = runTest {
        radio.sightings = seen(1L to obdLink)
        radio.replies = healthyCar + ("03" to "43010133")
        val watch = watch()
        saved.update(Garage::selectAnotherCar)
        watch.guided.connect(within = 8.seconds)
        assertEquals(0, saved.load().car(gti)!!.scans.size)
    }

    @Test
    fun aHeldLinkIsUsedInsteadOfSearchingSoNoSecondLinkOpens() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, gti)
        runCurrent()
        radio.sightings = flow { error("a held link needs no search") }
        assertEquals(GuidedStep.FirstRead(obdLink, emptyList(), gti), watch.guided.connect(within = 8.seconds))
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun aPhoneProblemStopsBeforeAnySearch() = runTest {
        radio.readiness = RadioReadiness.Off
        assertEquals(GuidedStep.Stopped(ScanProblem.BluetoothOff), watch().guided.connect(within = 8.seconds))
    }

    @Test
    fun nothingNearbyStopsWhenTheSearchEnds() = runTest {
        assertEquals(GuidedStep.Stopped(ScanProblem.NoAdapterFound), watch().guided.connect(within = 1.minutes))
    }

    @Test
    fun devicesThatAreNotNamedLikeAnAdapterAreNotPicked() = runTest {
        radio.sightings = seen(1L to speaker)
        assertEquals(GuidedStep.NoneLikely(seen = 1), watch().guided.connect(within = 1.minutes))
        assertEquals(emptyList(), radio.connected)
    }

    @Test
    fun anAdapterThatCannotReachTheCarStopsWithThatProblem() = runTest {
        radio.sightings = seen(1L to obdLink)
        radio.replies = healthyCar + ("0100" to "UNABLE TO CONNECT")
        assertEquals(GuidedStep.Stopped(ScanProblem.NoCar), watch().guided.connect(within = 8.seconds))
    }

    @Test
    fun aScanThatCouldNotReadTheCodesIsNotAFirstRead() = runTest {
        radio.sightings = seen(1L to obdLink)
        radio.replies = healthyCar + ("03" to "NO DATA")
        assertEquals(GuidedStep.CodesNotRead(obdLink), watch().guided.connect(within = 8.seconds))
    }

    @Test
    fun aSlowSetupSaysWhereItIsAndTheNextAskGetsTheSameAttemptsResult() = runTest {
        radio.sightings = seen(20L to obdLink)
        val guided = watch().guided
        assertEquals(GuidedStep.StillTrying(GuidedStage.Searching), guided.connect(within = 8.seconds))
        assertEquals(GuidedStep.StillTrying(GuidedStage.Searching), guided.connect(within = 8.seconds))
        assertEquals(GuidedStep.FirstRead(obdLink, emptyList(), gti), guided.connect(within = 8.seconds))
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun aResultNobodyHeardForAMinuteIsNotGivenLater() = runTest {
        radio.sightings = seen()
        val guided = watch().guided
        assertEquals(GuidedStep.StillTrying(GuidedStage.Searching), guided.connect(within = 1.seconds))
        testScheduler.advanceTimeBy(2.minutes)
        radio.sightings = seen(1L to obdLink)
        assertEquals(GuidedStep.FirstRead(obdLink, emptyList(), gti), guided.connect(within = 8.seconds))
    }

    @Test
    fun aReadOfTheUsersCarStillRunningWhenTheCallMovesToAGuestCarFilesNothingAndIsNotGivenLater() = runTest {
        radio.sightings = seen(20L to obdLink)
        radio.replies = healthyCar + vinReply(corollaVin) + ("03" to "43010300")
        val watch = watch()
        assertEquals(GuidedStep.StillTrying(GuidedStage.Searching), watch.guided.connect(within = 8.seconds))
        watch.callOnGuest()
        testScheduler.advanceTimeBy(30.seconds)
        runCurrent()
        assertEquals(emptyList(), saved.load().car(gti)!!.scans)
        assertTrue(watch.guided.connect(within = 8.seconds) !is GuidedStep.Looked)
    }

    private suspend fun TestScope.adapterInTheAccordWithTheGtiPicked(): GuidedConnect {
        saved.update { it.add(accord, "Accord", civicVin).add(gti, "GTI", corollaVin) }
        radio.replies = healthyCar + vinReply(civicVin) + ("03" to "43010301")
        return watch(withCar = false).guided
    }

    @Test
    fun aReadThatMovesTheCallToAnotherGarageCarSaysSoOnce() = runTest {
        radio.sightings = seen(1L to obdLink)
        val guided = adapterInTheAccordWithTheGtiPicked()
        assertEquals(GuidedStep.FirstRead(obdLink, p0301, accord, switchedCar = true), guided.connect(within = 8.seconds))
        assertEquals(accord, saved.load().ownCar)
        assertEquals(GuidedStep.FirstRead(obdLink, p0301, accord), guided.connect(within = 8.seconds))
    }

    @Test
    fun aSlowReadThatMovedTheCallToAnotherGarageCarSaysSoOnTheNextAskWithoutReadingAgain() = runTest {
        radio.sightings = seen(20L to obdLink)
        val guided = adapterInTheAccordWithTheGtiPicked()
        assertEquals(GuidedStep.StillTrying(GuidedStage.Searching), guided.connect(within = 8.seconds))
        testScheduler.advanceTimeBy(30.seconds)
        assertEquals(accord, saved.load().ownCar)
        assertEquals(GuidedStep.FirstRead(obdLink, p0301, accord, switchedCar = true), guided.connect(within = 8.seconds))
        assertEquals(1, scans())
    }

    @Test
    fun aSlowReadIsNotGivenAfterTheUserPicksAnotherCar() = runTest {
        radio.sightings = seen(20L to obdLink)
        val guided = adapterInTheAccordWithTheGtiPicked()
        assertEquals(GuidedStep.StillTrying(GuidedStage.Searching), guided.connect(within = 8.seconds))
        testScheduler.advanceTimeBy(30.seconds)
        saved.update { it.add(wagon, "Wagon") }
        assertEquals(GuidedStep.FirstRead(obdLink, p0301, accord, switchedCar = true), guided.connect(within = 8.seconds))
        assertEquals(2, scans())
    }

    private fun everySecond(adapter: NearbyAdapter) = flow {
        while (true) {
            delay(1.seconds)
            emit(adapter)
        }
    }

    @Test
    fun aScreenSearchStillRunningDoesNotEraseAGuidedReadOfANewCar() = runTest {
        radio.sightings = everySecond(obdLink)
        val watch = watch(withCar = false)
        val screen = launch { watch.scanning.search(target = null) }
        testScheduler.advanceTimeBy(500)
        assertEquals(GuidedStep.NeedsName(obdLink, emptyList()), watch.guided.connect(within = 8.seconds))
        testScheduler.advanceTimeBy(40.seconds)
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertTrue(screen.isCompleted)
    }

    @Test
    fun aScreenSearchStartedDuringAGuidedReadIsRefusedSoTheReadKeepsItsResult() = runTest {
        radio.sightings = everySecond(obdLink)
        radio.connectTakes = 3.seconds
        val watch = watch(withCar = false)
        val guided = async { watch.guided.connect(within = 8.seconds) }
        testScheduler.advanceTimeBy(1_500)
        assertIs<ScanState.ReadingCar>(watch.scanning.state.value)
        watch.scanning.search(target = null)
        assertEquals(GuidedStep.NeedsName(obdLink, emptyList()), guided.await())
        testScheduler.advanceTimeBy(40.seconds)
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
    }

    @Test
    fun aScreenSearchStartedDuringAGuidedSearchTakesOverAndTheGuideSaysSo() = runTest {
        radio.sightings = everySecond(speaker)
        val watch = watch()
        val guided = async { watch.guided.connect(within = 8.seconds) }
        testScheduler.advanceTimeBy(2.seconds)
        launch { watch.scanning.search(target = null) }
        assertEquals(GuidedStep.CutShort(SearchCut.NewSearch), guided.await())
    }

    @Test
    fun anAdapterPickedOnScreenDuringAGuidedSearchTakesOverAndKeepsItsResult() = runTest {
        radio.sightings = everySecond(speaker)
        val watch = watch()
        val guided = async { watch.guided.connect(within = 8.seconds) }
        testScheduler.advanceTimeBy(2.seconds)
        launch { watch.scanning.read(obdLink, gti) }
        assertEquals(GuidedStep.CutShort(SearchCut.Read), guided.await())
        testScheduler.advanceTimeBy(40.seconds)
        assertEquals(ScanState.Found(gti), watch.scanning.state.value)
    }

    @Test
    fun aScanPanelDismissedDuringAGuidedSearchEndsItAndStaysDismissed() = runTest {
        radio.sightings = everySecond(speaker)
        val watch = watch()
        val guided = async { watch.guided.connect(within = 8.seconds) }
        testScheduler.advanceTimeBy(2.seconds)
        watch.scanning.dismiss()
        assertEquals(GuidedStep.CutShort(SearchCut.Dismissed), guided.await())
        testScheduler.advanceTimeBy(40.seconds)
        assertEquals(ScanState.Idle, watch.scanning.state.value)
    }

    @Test
    fun anAttemptThatFailedIsNotGivenAgainSoTheNextAskRetries() = runTest {
        radio.sightings = seen(1L to obdLink)
        val failingOnce = object : AdapterRadio by radio {
            var failed = false

            override fun readiness(): RadioReadiness {
                if (!failed) {
                    failed = true
                    error("the radio failed")
                }
                return radio.readiness()
            }
        }
        val guided = watch(radio = failingOnce).guided
        assertFailsWith<IllegalStateException> { guided.connect(within = 8.seconds) }
        assertEquals(GuidedStep.FirstRead(obdLink, emptyList(), gti), guided.connect(within = 8.seconds))
    }

    private fun scans() = radio.links.sumOf { link -> link.sent.count { it == "0A" } }

    @Test
    fun aGuidedCallAfterAnInAppPickReportsTheCarWaitingForANameWithoutReadingAgain() = runTest {
        radio.sightings = everySecond(speaker)
        val watch = watch(withCar = false)
        val guided = async { watch.guided.connect(within = 8.seconds) }
        testScheduler.advanceTimeBy(2.seconds)
        launch { watch.scanning.read(obdLink, target = null) }
        assertEquals(GuidedStep.CutShort(SearchCut.Read), guided.await())
        testScheduler.advanceTimeBy(10.seconds)
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertEquals(GuidedStep.NeedsName(obdLink, emptyList()), watch.guided.connect(within = 8.seconds))
        assertEquals(offer, watch.scanning.state.value)
        assertEquals(1, scans())
    }

    @Test
    fun aNewCarWhoseCodesCouldNotBeReadNeedsANameAndSaysTheCodesAreUnknown() = runTest {
        radio.sightings = seen(1L to obdLink)
        radio.replies = healthyCar + ("03" to "NO DATA")
        assertEquals(GuidedStep.NeedsName(obdLink, codes = null), watch(withCar = false).guided.connect(within = 8.seconds))
    }

    @Test
    fun aGuidedCallWithACarWaitingForANameAndNoHeldLinkDoesNotSearchOverTheSheet() = runTest {
        val watch = watch(withCar = false)
        watch.scanning.read(obdLink, target = null)
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        radio.refuse = ScanProblem.NotAnAdapter
        radio.links.last().drop()
        testScheduler.advanceTimeBy(1.minutes)
        assertIs<LinkState.Lost>(watch.state.value)
        radio.sightings = flow { error("a car waiting for a name needs no search") }
        assertEquals(GuidedStep.NeedsName(adapter = null, codes = emptyList()), watch.guided.connect(within = 8.seconds))
        assertEquals(offer, watch.scanning.state.value)
    }
}
