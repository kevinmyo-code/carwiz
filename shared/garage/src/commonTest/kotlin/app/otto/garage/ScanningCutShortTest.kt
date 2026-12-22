package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ScanningCutShortTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio()
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private var outcome: ScanOutcome = ScanOutcome.NoCar(cloneProfile)

    private fun TestScope.scanning() = Scanning(
        radio,
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { _, _, _ ->
            delay(3.seconds)
            Connection.Open(outcome)
        },
        readOpenLink = { _, _ -> Connection.Open(outcome) },
        decodeVin = { vinNeverDecodes.decode(it) },
    )

    @Test
    fun aReadCutByClosingTheAppIsOverSoTheNextNewCarIsOffered() = runTest {
        saved.load()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        val read = launch { scanning.read(obdLink, target = null) }
        testScheduler.advanceTimeBy(1.seconds)
        assertIs<ScanState.ReadingCar>(scanning.state.value)
        read.cancelAndJoin()
        assertEquals(ScanState.Idle, scanning.state.value)
        scanning.refresh(obdLink)
        assertEquals(corollaVin, assertIs<ScanState.NewCar>(scanning.state.value).vin)
    }

    @Test
    fun aReadThatWaitsBehindACutReadStillRuns() = runTest {
        saved.load()
        saved.update { it.add(CarId("civic"), "Daily driver", civicVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin))
        val scanning = scanning()
        val cut = launch { scanning.read(obdLink, target = null) }
        testScheduler.advanceTimeBy(1.seconds)
        val waiting = async { scanning.read(obdLink, target = null) }
        runCurrent()
        cut.cancelAndJoin()
        runCurrent()
        assertIs<ScanState.ReadingCar>(scanning.state.value)
        assertIs<ReadEnd.Filed>(waiting.await())
        assertEquals(ScanState.Found(CarId("civic")), scanning.state.value)
    }

    @Test
    fun aSearchCutByClosingTheAppIsOver() = runTest {
        radio.sightings = flow {
            emit(obdLink)
            awaitCancellation()
        }
        val scanning = scanning()
        val search = launch { scanning.search(target = null) }
        runCurrent()
        assertIs<ScanState.Searching>(scanning.state.value)
        search.cancelAndJoin()
        assertEquals(ScanState.Idle, scanning.state.value)
    }
}
