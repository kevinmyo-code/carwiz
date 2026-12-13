package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.obd.AdapterProfile
import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ScanningTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio()
    private val file = MemoryFile()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()))
    private var outcome: ScanOutcome = ScanOutcome.NoCar(cloneProfile)
    private val profilesGiven = mutableListOf<AdapterProfile?>()
    private val adaptersRead = mutableListOf<NearbyAdapter>()
    private var refused: ScanProblem? = null
    private var readTakes = Duration.ZERO
    private var refreshTakes = Duration.ZERO
    private val told = CarId("told")
    private val toldCorolla = CarDetails("Toyota", "Corolla", 2018, engine = null, fuel = Fuel.Gasoline)

    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun TestScope.scanning() = Scanning(
        radio,
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { adapter, known ->
            adaptersRead += adapter
            profilesGiven += known
            delay(readTakes)
            refused?.let { Connection.Failed(it) } ?: Connection.Open(outcome)
        },
        readOpenLink = {
            delay(refreshTakes)
            refused?.let { Connection.Failed(it) } ?: Connection.Open(outcome)
        },
        log = log,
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
        runCurrent()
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
        assertEquals(listOf(obdLink), adaptersRead)
        val reloaded = GarageStore(file, KeptCopies()).load().garage
        assertEquals(listOf(scan(1_000, carScan(civicVin, stored = codes("P0420")))), reloaded.car(CarId("civic"))?.scans)
        assertEquals(CarId("civic"), reloaded.selected)
    }

    @Test
    fun aSecondReadNeverErasesAnUnsavedScan() = runTest {
        saved.load()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        val first = assertIs<ReadEnd.Unfiled>(scanning.read(obdLink, target = null))
        val offer = scanning.state.value
        refused = ScanProblem.LinkLost
        assertEquals(first, scanning.read(obdLink, target = null))
        assertEquals(offer, scanning.state.value)
        assertEquals(listOf(obdLink), adaptersRead)
    }

    @Test
    fun aReadThatWaitsBehindAnotherKeepsTheFirstReadsUnsavedScan() = runTest {
        saved.load()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        readTakes = 3.seconds
        val scanning = scanning()
        val first = async { scanning.read(obdLink, target = null) }
        testScheduler.advanceTimeBy(1.seconds)
        val second = async { scanning.read(obdLink, target = null) }
        testScheduler.advanceTimeBy(1.seconds)
        assertIs<ScanState.ReadingCar>(scanning.state.value)
        val firstEnd = assertIs<ReadEnd.Unfiled>(first.await())
        assertEquals(firstEnd, second.await())
        assertEquals(firstEnd.scan, assertIs<ScanState.NewCar>(scanning.state.value).scan)
        assertEquals(listOf(obdLink), adaptersRead)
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
    fun aCarOttoHeardAboutOnACallIsOfferedForANewVinAndClaimsTheScanKeepingWhatTheUserSaid() = runTest {
        saved.load()
        saved.update { it.hear(toldCorolla, Miles(64_000), setOf(CriticalDetail.Engine), at(500), told) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0420")))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        assertEquals(listOf(told), assertIs<ScanState.NewCar>(scanning.state.value).couldBe.map { it.id })
        scanning.claim(told)
        assertEquals(ScanState.Found(told), scanning.state.value)
        val car = GarageStore(file, KeptCopies()).load().garage.cars.single()
        assertEquals(told, car.id)
        assertEquals("Toyota Corolla", car.name)
        assertEquals(corollaVin, car.vin)
        assertEquals(listOf(scan(1_000, carScan(corollaVin, stored = codes("P0420")))), car.scans)
        assertEquals(toldCorolla, car.told)
        assertEquals(mapOf(CriticalDetail.Engine to at(500)), car.notKnown)
        assertEquals(OdometerReading(Miles(64_000), at(500)), car.odometer)
    }

    @Test
    fun aNewCarOfferKeepsItsVinAndToldDetailsOutOfTheLog() = runTest {
        saved.load()
        saved.update { it.hear(toldCorolla, Miles(64_000), setOf(CriticalDetail.Engine), at(500), told) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        assertIs<ScanState.NewCar>(scanning.state.value)
        val leaked = lines.filter { line -> listOf(corollaVin.value, corollaVin.toString(), "Corolla", "64000").any { it in line } }
        assertEquals(emptyList(), leaked)
        assertEquals("Otto/Scan scan ended: NewCar", lines.last())
    }

    @Test
    fun addingOrClaimingAScannedCarLogsItsIdAndNotItsVin() = runTest {
        saved.load()
        saved.update { it.hear(toldCorolla, null, emptySet(), at(500), told) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        scanning.addCar("Mum's Corolla")
        scanning.dismiss()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin))
        scanning.read(obdLink, target = null)
        scanning.claim(told)
        val leaked = lines.filter { line -> listOf(corollaVin, civicVin).any { it.value in line || it.toString() in line } }
        assertEquals(emptyList(), leaked)
        assertEquals(listOf("Otto/Scan added car new", "Otto/Scan claimed by car told"), lines.filter { "added car" in it || "claimed by car" in it })
    }

    @Test
    fun theClaimedCarHasItsNewVinDecoded() = runTest {
        val decoded = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet())
        saved.load()
        saved.update { it.hear(toldCorolla, null, emptySet(), at(500), told) }
        backgroundScope.launch { VinDecoding(saved, VinDecoder { decoded }).run() }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        scanning.claim(told)
        runCurrent()
        assertEquals(decoded, saved.garage.value?.car(told)?.decode)
    }

    @Test
    fun theAdapterProfileIsKeptOnThePhoneAndGivenToItsNextScan() = runTest {
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        assertEquals(mapOf(obdLink.address to cloneProfile), GarageStore(file, KeptCopies()).load().garage.adapters)
        scanning.dismiss()
        scanning.read(obdLink, target = null)
        scanning.dismiss()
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
    fun anAdapterOnACarOfTheNewStandardStillHasItsProfileKept() = runTest {
        outcome = ScanOutcome.NewStandard(cloneProfile)
        scanning().read(obdLink, target = null)
        assertEquals(mapOf(obdLink.address to cloneProfile), saved.garage.value?.adapters)
    }

    @Test
    fun eachWayAScanFailsIsNamed() = runTest {
        saved.load()
        val cases = listOf(
            ScanOutcome.AdapterSilent to ScanProblem.AdapterSilent,
            ScanOutcome.NoCar(cloneProfile) to ScanProblem.NoCar,
            ScanOutcome.NewStandard(cloneProfile) to ScanProblem.NewStandard,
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
        refused = ScanProblem.CouldNotConnect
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
                "Otto/Scan scan ended: Found",
            ),
            lines,
        )
    }

    @Test
    fun settlingWaitsForAScanThatFinishesDuringItSoAWipeAfterItSticks() = runTest {
        saved.load()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        readTakes = 3.seconds
        val scanning = scanning()
        launch { scanning.read(obdLink, target = null) }
        testScheduler.advanceTimeBy(1.seconds)
        val wipe = launch {
            scanning.settle()
            saved.update { Garage() }
        }
        testScheduler.advanceTimeBy(5.seconds)
        wipe.join()
        assertEquals(Garage(), saved.garage.value)
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun settlingWaitsForARefreshThatFinishesDuringItSoAWipeAfterItSticks() = runTest {
        saved.load()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        refreshTakes = 3.seconds
        val scanning = scanning()
        launch { scanning.refresh(obdLink) }
        testScheduler.advanceTimeBy(1.seconds)
        val wipe = launch {
            scanning.settle()
            saved.update { Garage() }
        }
        testScheduler.advanceTimeBy(5.seconds)
        wipe.join()
        assertEquals(Garage(), saved.garage.value)
    }

    @Test
    fun dismissGoesBackToIdle() = runTest {
        radio.readiness = RadioReadiness.Off
        val scanning = scanning()
        scanning.search(target = null)
        scanning.dismiss()
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun aRefreshFilesNewCodesUnderTheLinkedCarWithoutTouchingTheScanPanel() = runTest {
        saved.load()
        saved.update { it.add(CarId("corolla"), "Corolla") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan())
        val scanning = scanning()
        scanning.read(obdLink, target = CarId("corolla"))
        val panel = scanning.state.value
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(listOf(obdLink), adaptersRead)
        assertEquals(panel, scanning.state.value)
        assertEquals(listOf(codes(), codes("P0420")), saved.garage.value?.car(CarId("corolla"))?.scans?.map { it.reads.stored })
    }

    @Test
    fun aRefreshThatReachesNoCarFilesNothing() = runTest {
        saved.load()
        saved.update { it.add(CarId("corolla"), "Corolla") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan())
        val scanning = scanning()
        scanning.read(obdLink, target = CarId("corolla"))
        val before = saved.garage.value
        outcome = ScanOutcome.NoCar(cloneProfile)
        scanning.refresh(obdLink)
        refused = ScanProblem.CouldNotConnect
        scanning.refresh(obdLink)
        assertEquals(before, saved.garage.value)
    }

    @Test
    fun aRefreshAfterAScanOfAnotherCarDoesNotFileUnderTheFirstCar() = runTest {
        saved.load()
        saved.update { it.add(CarId("corolla"), "Corolla") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan())
        val scanning = scanning()
        scanning.read(obdLink, target = CarId("corolla"))
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin))
        scanning.read(obdLink, target = null)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(1, saved.garage.value?.car(CarId("corolla"))?.scans?.size)
    }
}
