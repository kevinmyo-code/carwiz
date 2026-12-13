package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class GuidedConnectTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val speaker = NearbyAdapter("00:22", "Kitchen speaker")
    private val gti = CarId("gti")
    private val radio = FakeRadio()
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun TestScope.watch(): CarWatch {
        saved.update { it.add(gti, "GTI") }
        return CarWatch(
            backgroundScope,
            radio,
            saved,
            SavedHold(MemoryFile()),
            MutableStateFlow(true),
            callUp = flowOf(true),
            now = { at(1_000) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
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
}
