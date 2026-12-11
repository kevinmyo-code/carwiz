package app.otto.garage

import app.otto.obd.AdapterProfile
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

private val idleLink = object : ByteLink {
    override val incoming: Flow<ByteArray> = emptyFlow()

    override suspend fun write(bytes: ByteArray) = Unit
}

class FakeRadio(
    var readiness: RadioReadiness = RadioReadiness.Ready,
    var sightings: Flow<NearbyAdapter> = emptyFlow(),
    var connects: Boolean = true,
) : AdapterRadio {
    val connected = mutableListOf<NearbyAdapter>()

    override fun readiness() = readiness

    override fun sightings() = sightings

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> {
        connected += adapter
        return if (connects) Connection.Open(use(idleLink)) else Connection.Failed(ScanProblem.CouldNotConnect)
    }
}

class ScanningTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio()
    private val file = MemoryFile()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()))
    private var outcome: ScanOutcome = ScanOutcome.NoCar(cloneProfile)
    private val profilesGiven = mutableListOf<AdapterProfile?>()

    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun TestScope.scanning() = Scanning(
        radio,
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        log = log,
        scanCar = { _, known -> outcome.also { profilesGiven += known } },
    )

    @Test
    fun bluetoothOffFailsBeforeSearching() = runTest {
        radio.readiness = RadioReadiness.Off
        val scanning = scanning()
        scanning.search(target = null)
        assertEquals(ScanState.Failed(ScanProblem.BluetoothOff, target = null), scanning.state.value)
    }

    @Test
    fun missingPermissionFailsBeforeSearching() = runTest {
        radio.readiness = RadioReadiness.NotAllowed
        val scanning = scanning()
        scanning.search(target = CarId("civic"))
        assertEquals(ScanState.Failed(ScanProblem.NotAllowed, target = CarId("civic")), scanning.state.value)
    }

    @Test
    fun olderAndroidWithLocationOffFailsBeforeSearching() = runTest {
        radio.readiness = RadioReadiness.LocationOff
        val scanning = scanning()
        scanning.search(target = null)
        assertEquals(ScanState.Failed(ScanProblem.LocationOff, target = null), scanning.state.value)
    }

    @Test
    fun sightingsAreJoinedByAddressWithLikelyAdaptersFirst() = runTest {
        radio.sightings = flow {
            emit(NearbyAdapter("aa", null))
            emit(NearbyAdapter("bb", "Kitchen speaker"))
            emit(NearbyAdapter("cc", null))
            emit(NearbyAdapter("cc", "V-LINK"))
            emit(NearbyAdapter("dd", "OBDII"))
            awaitCancellation()
        }
        val scanning = scanning()
        val search = launch { scanning.search(target = null) }
        yield()
        val adapters = assertIs<ScanState.Searching>(scanning.state.value).adapters
        assertEquals(listOf("V-LINK", "OBDII", "Kitchen speaker", null), adapters.map { it.name })
        search.cancel()
    }

    @Test
    fun searchThatFindsNothingSaysSo() = runTest {
        radio.sightings = flow { awaitCancellation() }
        val scanning = scanning()
        scanning.search(target = null)
        assertEquals(ScanState.Failed(ScanProblem.NoAdapterFound, target = null), scanning.state.value)
    }

    @Test
    fun searchThatFoundAdaptersKeepsThemListedWhenItStops() = runTest {
        radio.sightings = flow {
            emit(obdLink)
            awaitCancellation()
        }
        val scanning = scanning()
        scanning.search(target = null)
        assertEquals(ScanState.Searching(listOf(obdLink), target = null), scanning.state.value)
    }

    @Test
    fun scanOfASavedCarIsFiledUnderItAndKeptOnThePhone() = runTest {
        saved.load()
        saved.update { it.add(CarId("civic"), "Daily driver", civicVin).add(CarId("corolla"), "Corolla") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0420")))
        val scanning = scanning()
        scanning.read(obdLink, target = CarId("corolla"))
        assertEquals(ScanState.Found(CarId("civic")), scanning.state.value)
        assertEquals(listOf(obdLink), radio.connected)
        val reloaded = GarageStore(file, KeptCopies()).load().garage
        assertEquals(listOf(scan(1_000, carScan(civicVin, stored = codes("P0420")))), reloaded.car(CarId("civic"))?.scans)
        assertEquals(CarId("civic"), reloaded.selected)
    }

    @Test
    fun scanOfAnUnknownCarIsOfferedAndAddedByName() = runTest {
        saved.load()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        val offer = assertIs<ScanState.NewCar>(scanning.state.value)
        assertEquals(corollaVin, offer.vin)
        scanning.addCar("Mum's Corolla")
        assertEquals(ScanState.Found(CarId("new")), scanning.state.value)
        val car = saved.garage.value?.car(CarId("new"))
        assertEquals("Mum's Corolla", car?.name)
        assertEquals(corollaVin, car?.vin)
        assertEquals(1, car?.scans?.size)
    }

    @Test
    fun theAdapterProfileIsKeptOnThePhoneAndGivenToItsNextScan() = runTest {
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        assertEquals(mapOf(obdLink.address to cloneProfile), GarageStore(file, KeptCopies()).load().garage.adapters)
        scanning.read(obdLink, target = null)
        scanning.read(NearbyAdapter("22:33", "Other adapter"), target = null)
        assertEquals(listOf(null, cloneProfile, null), profilesGiven)
    }

    @Test
    fun anAdapterThatCouldNotReachTheCarStillHasItsProfileKept() = runTest {
        outcome = ScanOutcome.NoCar(cloneProfile)
        scanning().read(obdLink, target = null)
        assertEquals(mapOf(obdLink.address to cloneProfile), saved.garage.value?.adapters)
    }

    @Test
    fun eachWayAScanFailsIsNamed() = runTest {
        saved.load()
        val cases = listOf(
            ScanOutcome.AdapterSilent to ScanProblem.AdapterSilent,
            ScanOutcome.NoCar(cloneProfile) to ScanProblem.NoCar,
            ScanOutcome.LinkLost to ScanProblem.LinkLost,
        )
        for ((result, problem) in cases) {
            outcome = result
            val scanning = scanning()
            scanning.read(obdLink, target = null)
            assertEquals(ScanState.Failed(problem, target = null), scanning.state.value)
        }
    }

    @Test
    fun adapterThatWillNotConnectIsNamed() = runTest {
        radio.connects = false
        val scanning = scanning()
        scanning.read(obdLink, target = CarId("civic"))
        assertEquals(ScanState.Failed(ScanProblem.CouldNotConnect, target = CarId("civic")), scanning.state.value)
    }

    @Test
    fun theScanIsLoggedFromSearchToTheCarItWasFiledUnder() = runTest {
        saved.load()
        saved.update { it.add(CarId("civic"), "Daily driver", civicVin) }
        radio.sightings = flow {
            emit(NearbyAdapter("00:11", null))
            emit(NearbyAdapter("00:11", "OBDLink CX"))
            emit(NearbyAdapter("00:11", "OBDLink CX"))
        }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin))
        val scanning = scanning()
        scanning.search(target = null)
        scanning.read(obdLink, target = null)
        assertEquals(
            listOf(
                "Otto/Scan search for null: radio Ready",
                "Otto/Scan seen 00:11 null",
                "Otto/Scan seen 00:11 OBDLink CX",
                "Otto/Scan search ended, found 1",
                "Otto/Scan connect 00:11 OBDLink CX",
                "Otto/Scan scan ended: Found(car=CarId(value=civic))",
            ),
            lines,
        )
    }

    @Test
    fun dismissGoesBackToIdle() = runTest {
        radio.readiness = RadioReadiness.Off
        val scanning = scanning()
        scanning.search(target = null)
        scanning.dismiss()
        assertEquals(ScanState.Idle, scanning.state.value)
    }
}
