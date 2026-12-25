package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.AdapterProfile
import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest


@OptIn(ExperimentalCoroutinesApi::class)
class ScanningSettleAndRefreshTest {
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
    private val corolla = CarId("corolla")

    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun TestScope.scanning() = Scanning(
        radio,
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { adapter, known, _ ->
            adaptersRead += adapter
            profilesGiven += known
            delay(readTakes)
            refused?.let { Connection.Failed(it) } ?: Connection.Open(outcome)
        },
        readOpenLink = { _, _ ->
            delay(refreshTakes)
            refused?.let { Connection.Failed(it) } ?: Connection.Open(outcome)
        },
        decodeVin = { VinDecode.Failed(LookupProblem.Unreachable) },
        log = log,
    )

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
        saved.update { it.add(corolla, "Corolla", corollaVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = corolla)
        scanning.onAdapter.linkDropped()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin))
        scanning.read(obdLink, target = null)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(1, saved.load().car(corolla)?.scans?.size)
    }

    @Test
    fun aReadOfAPickedCarThatFailsMakesThatCarTheOneTheLinkReads() = runTest {
        val civic = CarId("civic")
        saved.update { it.add(corolla, "Corolla").add(civic, "Civic") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan())
        val scanning = scanning()
        scanning.read(obdLink, target = corolla)
        outcome = ScanOutcome.NoCar(cloneProfile)
        scanning.read(obdLink, target = civic)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(listOf(codes("P0420")), saved.load().car(civic)?.scans?.map { it.reads.stored })
        assertEquals(1, saved.load().car(corolla)?.scans?.size)
    }

    @Test
    fun aScanWithNoVinAfterTheLinkDroppedFilesNothingOnACarThatGivesItsVin() = runTest {
        saved.update { it.add(corolla, "Corolla", corollaVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = corolla)
        scanning.onAdapter.linkDropped()
        outcome = ScanOutcome.NoCar(cloneProfile)
        scanning.read(obdLink, target = null)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(1, saved.load().car(corolla)?.scans?.size)
    }

    @Test
    fun aRefreshAfterTheCarTheLinkReadWasDeletedFilesOnTheSelectedCar() = runTest {
        val duplicate = CarId("duplicate")
        saved.update { it.add(corolla, "Corolla").add(duplicate, "Corolla again") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan())
        val scanning = scanning()
        scanning.read(obdLink, target = duplicate)
        saved.update { it.delete(duplicate) }
        scanning.refresh(obdLink)
        assertEquals(1, saved.load().car(corolla)?.scans?.size)
    }

    @Test
    fun aRefreshWhoseVinMatchesNoCarIsLoggedWithoutTheVinWhileTheSelectedCarHasAVin() = runTest {
        saved.load()
        saved.update { it.add(corolla, "Corolla", corollaVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = corolla)
        val before = saved.garage.value?.cars
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(before, saved.garage.value?.cars)
        assertEquals(listOf("Otto/Scan refresh offered as a new car: its VIN matches no car"), lines.filter { it.startsWith("Otto/Scan refresh") })
        assertEquals(emptyList(), lines.filter { civicVin.value in it || civicVin.value.takeLast(4) in it })
    }

    @Test
    fun aRefreshOfAnotherCarWhileTheSelectedCarHasAVinIsOfferedAsANewCarOnceAndSaysTheLinkReadsAnotherCar() = runTest {
        saved.load()
        saved.update { it.add(corolla, "F-150", corollaVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0171")))
        val scanning = scanning()
        scanning.refresh(obdLink)
        assertIs<ScanState.NewCar>(scanning.state.value)
        assertEquals(AdapterPlace.UnknownCar(), scanning.onAdapter.place())
        scanning.dismiss()
        scanning.refresh(obdLink)
        assertEquals(ScanState.Idle, scanning.state.value)
        scanning.refresh(obdLink)
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun addingTheOfferedCarSelectsItAndTheLinkReadsItsOwnCarAgain() = runTest {
        saved.load()
        saved.update { it.add(corolla, "F-150", corollaVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0171")))
        val scanning = scanning()
        scanning.refresh(obdLink)
        scanning.addCar("Cherokee")
        assertEquals(civicVin, saved.load().car(CarId("new"))?.vin)
        assertEquals(SelectedCar.Own(CarId("new")), saved.load().selected)
        assertEquals(AdapterPlace.PickedCar, scanning.onAdapter.place())
    }

    @Test
    fun aRefreshWithoutAVinWhileTheSelectedCarHasOneSaysTheVinWasNotRead() = runTest {
        saved.load()
        saved.update { it.add(corolla, "F-150", corollaVin) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin))
        val scanning = scanning()
        scanning.read(obdLink, target = corolla)
        scanning.onAdapter.linkDropped()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(stored = codes("P0420")))
        scanning.refresh(obdLink)
        assertEquals(AdapterPlace.CarWithoutVin, scanning.onAdapter.place())
    }

    @Test
    fun aRefreshOfACarAddedByHandSavesItsCodesAndItsVinOnceTheUserSaysItIsThatCar() = runTest {
        setUpCorolla()
        val scanning = scanning()
        scanning.refresh(obdLink)
        assertEquals(null, saved.garage.value?.car(corolla)?.vin)
        assertIs<ScanState.NewCar>(scanning.state.value)
        scanning.claim(corolla)
        assertEquals(corollaVin, saved.garage.value?.car(corolla)?.vin)
        assertEquals(listOf(codes("P0420")), saved.garage.value?.car(corolla)?.scans?.map { it.reads.stored })
        assertEquals(ScanState.Found(corolla), scanning.state.value)
    }

    @Test
    fun aNewVinThatTheUserPutsOnTheSelectedCarMakesItTheCarTheLinkReads() = runTest {
        setUpCorolla()
        val scanning = scanning()
        scanning.refresh(obdLink)
        scanning.claim(corolla)
        assertEquals(corolla, scanning.onAdapter.garageCar())
    }

    private suspend fun setUpCorolla() {
        saved.load()
        saved.update { it.add(corolla, "New car") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0420")))
    }
}
