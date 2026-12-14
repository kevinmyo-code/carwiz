package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ScanAfterEraseTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val file = MemoryFile()
    private val lines = mutableListOf<String>()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()), DebugLog { _, message -> lines += message })
    private var reply = CompletableDeferred<Connection<ScanOutcome>>()
    private val dropped = "a garage save from a read that began before the erase was dropped"

    private val scanning = Scanning(
        FakeRadio(),
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { _, _, _ -> reply.await() },
        readOpenLink = { _, _ -> reply.await() },
        decodeVin = { VinDecode.Failed(LookupProblem.Unreachable) },
    )

    private suspend fun onThePhone() = GarageStore(file, KeptCopies()).load().garage

    @Test
    fun aReadThatEndsAfterTheEraseSavesNoAdapter() = runTest {
        for (outcome in listOf(ScanOutcome.NoCar(cloneProfile), ScanOutcome.NewStandard(cloneProfile), ScanOutcome.Scanned(cloneProfile, carScan()))) {
            reply = CompletableDeferred()
            backgroundScope.launch { scanning.read(obdLink, target = null) }
            runCurrent()
            saved.erase()
            reply.complete(Connection.Open(outcome))
            runCurrent()
            assertEquals(Garage(), onThePhone(), "$outcome")
            assertEquals(Garage(), saved.garage.value, "$outcome")
            assertEquals(ScanState.Failed(ScanProblem.LinkLost, target = null), scanning.state.value, "$outcome")
        }
        assertEquals(List(3) { dropped }, lines)
    }

    @Test
    fun aRefreshThatEndsAfterTheEraseSavesNoAdapter() = runTest {
        backgroundScope.launch { scanning.refresh(obdLink) }
        runCurrent()
        saved.erase()
        reply.complete(Connection.Open(ScanOutcome.Scanned(cloneProfile, carScan())))
        runCurrent()
        assertEquals(Garage(), onThePhone())
        assertEquals(listOf(dropped), lines)
    }

    @Test
    fun aReadThatStartsAfterTheEraseSavesAsUsual() = runTest {
        saved.erase()
        reply.complete(Connection.Open(ScanOutcome.Scanned(cloneProfile, carScan())))
        scanning.read(obdLink, target = null)
        assertEquals(mapOf(obdLink.address to cloneProfile), onThePhone().adapters)
        assertIs<ScanState.NewCar>(scanning.state.value)
        assertEquals(emptyList(), lines)
    }
}
