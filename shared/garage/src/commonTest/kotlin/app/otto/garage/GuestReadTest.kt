package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.DebugLog
import app.otto.obd.ScanAsks
import app.otto.obd.ScanOutcome
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class GuestReadTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val civic = CarId("civic")
    private val f150 = CarId("f150")
    private val file = MemoryFile()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()))
    private val pacifica = CarDetails("Chrysler", "Pacifica", 2019, null, null)
    private val decoded = mutableListOf<Vin>()
    private var outcome: ScanOutcome = ScanOutcome.Scanned(cloneProfile, carScan(corollaVin, stored = codes("P0300")))
    private var readGate = CompletableDeferred(Unit)
    private val asked = mutableListOf<ScanAsks>()
    private val look = ScanUse.Guest(SinceClearedAsk.Skip)

    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun scanning() = Scanning(
        FakeRadio(),
        saved,
        now = { at(1_000) },
        newId = { CarId("new") },
        read = { _, _, asks ->
            asked += asks
            readGate.await()
            Connection.Open(outcome)
        },
        readOpenLink = { _, _ -> Connection.Open(outcome) },
        decodeVin = { vin ->
            decoded += vin
            VinDecode.Decoded(pacifica, emptySet())
        },
        log = log,
    )

    private suspend fun civicInTheGarage() = saved.update { it.add(civic, "Civic", civicVin) }

    @Test
    fun aGuestReadIsDecodedButNeverReachesTheGarageFile() = runTest {
        civicInTheGarage()
        val before = file.text
        val end = scanning().read(obdLink, look)
        val looked = assertIs<ReadEnd.Looked>(end)
        assertEquals(VinDecode.Decoded(pacifica, emptySet()), looked.decode)
        assertEquals(codes("P0300"), looked.scan.reads.stored)
        assertEquals(listOf(corollaVin), decoded)
        assertEquals(before, file.text)
    }

    @Test
    fun aPrePurchaseGuestReadAsksTheScanForTheReadsSinceTheCodesWereCleared() = runTest {
        scanning().read(obdLink, ScanUse.Guest(SinceClearedAsk.Read))
        assertEquals(listOf(SinceClearedAsk.Read), asked.map { it.sinceCleared })
        assertEquals(emptyList(), lines.filter { corollaVin.value in it })
    }

    @Test
    fun aGuestLookAndAnOwnReadSkipTheReadsSinceTheCodesWereCleared() = runTest {
        scanning().read(obdLink, look)
        scanning().read(obdLink, target = null)
        assertEquals(listOf(SinceClearedAsk.Skip, SinceClearedAsk.Skip), asked.map { it.sinceCleared })
    }

    @Test
    fun aGuestReadAskedAgainForThePrePurchaseCheckWaitsOnTheReadInFlight() = runTest {
        readGate = CompletableDeferred()
        val guided = GuidedConnect(backgroundScope, scanning(), MutableStateFlow(LinkState.Connected(obdLink)), saved, testScheduler.timeSource)
        assertIs<GuidedStep.StillTrying>(guided.readGuest(within = 1.seconds, SinceClearedAsk.Skip))
        val again = async { guided.readGuest(within = 8.seconds, SinceClearedAsk.Read) }
        runCurrent()
        readGate.complete(Unit)
        assertIs<GuidedStep.Looked>(again.await())
        assertEquals(listOf(SinceClearedAsk.Skip), asked.map { it.sinceCleared })
    }

    @Test
    fun aGuestReadLeavesNoOfferToAddTheCar() = runTest {
        civicInTheGarage()
        val scanning = scanning()
        scanning.read(obdLink, look)
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun aGuestReadWhoseVinIsAGarageCarsIsFiledOnThatCar() = runTest {
        civicInTheGarage()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0300")))
        val end = scanning().read(obdLink, look)
        assertEquals(civic, assertIs<ReadEnd.Filed>(end).car)
        assertEquals(1, saved.load().car(civic)!!.scans.size)
        assertEquals(emptyList(), decoded)
    }

    @Test
    fun aGuestReadLogsOnlyWhetherTheVinWasRead() = runTest {
        civicInTheGarage()
        scanning().read(obdLink, look)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null))
        scanning().read(obdLink, look)
        val leaked = lines.filter { line -> listOf(corollaVin.value, corollaVin.toString(), "Chrysler", "Pacifica").any { it in line } }
        assertEquals(emptyList(), leaked)
        assertEquals(
            listOf("Otto/Scan guest read: vin=read, nothing saved", "Otto/Scan guest read: vin=not_read, nothing saved"),
            lines.filter { "guest read" in it },
        )
    }

    @Test
    fun notMineTurnsTheNewCarOfferIntoAGuestReadAndSavesNothing() = runTest {
        civicInTheGarage()
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        assertIs<ScanState.NewCar>(scanning.state.value)
        val before = file.text
        val looked = scanning.notMine()
        assertEquals(codes("P0300"), looked?.scan?.reads?.stored)
        assertEquals(ScanState.Idle, scanning.state.value)
        assertEquals(before, file.text)
        assertNull(scanning.notMine())
    }

    @Test
    fun aGuestReadWhileTheOfferWaitsTakesTheOfferedScan() = runTest {
        civicInTheGarage()
        val scanning = scanning()
        scanning.read(obdLink, target = null)
        outcome = ScanOutcome.AdapterSilent
        val end = scanning.read(obdLink, look)
        assertEquals(codes("P0300"), assertIs<ReadEnd.Looked>(end).scan.reads.stored)
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun theGuidedGuestReadOnAHeldLinkGivesTheScanAndSavesNothing() = runTest {
        val radio = FakeRadio()
        radio.replies = healthyCar + vinReply(corollaVin) + ("03" to "43010300")
        val watch = guidedWatch(radio)
        civicInTheGarage()
        watch.scanning.read(obdLink, look)
        runCurrent()
        val before = file.text
        val step = assertIs<GuidedStep.Looked>(watch.guided.readGuest(within = 8.seconds, SinceClearedAsk.Skip))
        assertEquals(obdLink, step.adapter)
        assertEquals(listOf(obdLink), radio.connected)
        assertEquals(before, file.text)
    }

    @Test
    fun aVinlessGarageCarWhoseToldDetailsMatchNeverClaimsAGuestRead() = runTest {
        saved.update { it.hear(pacifica, null, emptySet(), at(500), CarId("told")) }
        val before = file.text
        val scanning = scanning()
        assertIs<ReadEnd.Looked>(scanning.read(obdLink, look))
        scanning.refresh(obdLink)
        assertEquals(before, file.text)
        assertEquals(emptyList(), saved.load().car(CarId("told"))!!.scans)
        assertEquals(ScanState.Idle, scanning.state.value)
    }

    @Test
    fun aRefreshAfterAGuestReadFilesNothingFromTheGuestCar() = runTest {
        civicInTheGarage()
        saved.update { it.select(civic) }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null, stored = codes("P0300")))
        val scanning = scanning()
        scanning.read(obdLink, look)
        val before = file.text
        scanning.refresh(obdLink)
        assertEquals(before, file.text)
        assertEquals(emptyList(), saved.load().car(civic)!!.scans)
    }

    @Test
    fun aRefreshAfterAGuestReadThatFailedFilesNothingOnTheCarReadBefore() = runTest {
        saved.update { it.add(f150, "F-150") }
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null))
        val scanning = scanning()
        scanning.read(obdLink, f150)
        outcome = ScanOutcome.NoCar(cloneProfile)
        assertIs<ReadEnd.Failed>(scanning.read(obdLink, look))
        scanning.onAdapter.callOnOwnCar()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null, stored = codes("P0300")))
        scanning.refresh(obdLink)
        assertEquals(listOf(codes()), saved.load().car(f150)!!.scans.map { it.reads.stored })
    }

    @Test
    fun aRefreshAfterAReadThatTheCallLeftForAGuestCarFailedFilesNothingOnTheUsersCar() = runTest {
        saved.update { it.add(f150, "F-150") }
        val scanning = scanning()
        val asked = scanning.onAdapter.callMark
        scanning.onAdapter.callOnGuest()
        outcome = ScanOutcome.NoCar(cloneProfile)
        assertIs<ReadEnd.Failed>(scanning.read(obdLink, ScanUse.Own(f150), asked))
        scanning.onAdapter.callOnOwnCar()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null, stored = codes("P0300")))
        scanning.refresh(obdLink)
        assertEquals(emptyList(), saved.load().car(f150)!!.scans)
    }

    @Test
    fun aRefreshAfterAGuestReadStillFilesAnExactVinMatch() = runTest {
        civicInTheGarage()
        val scanning = scanning()
        scanning.read(obdLink, look)
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0300")))
        scanning.refresh(obdLink)
        assertEquals(1, saved.load().car(civic)!!.scans.size)
    }

    @Test
    fun aReadForTheUsersCarThatTheCallLeftForAGuestCarFilesNothing() = runTest {
        saved.update { it.add(f150, "F-150") }
        val before = file.text
        val scanning = scanning()
        readGate = CompletableDeferred()
        val reading = async { scanning.read(obdLink, f150) }
        runCurrent()
        scanning.onAdapter.callOnGuest()
        readGate.complete(Unit)
        assertIs<ReadEnd.Looked>(reading.await())
        assertEquals(before, file.text)
    }

    @Test
    fun aRefreshAfterTheCallMovedToAGuestCarFilesNothingOnTheCarReadBefore() = runTest {
        civicInTheGarage()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes()))
        val scanning = scanning()
        scanning.read(obdLink, civic)
        scanning.onAdapter.callOnGuest()
        scanning.onAdapter.linkDropped()
        outcome = ScanOutcome.Scanned(cloneProfile, carScan(vin = null, stored = codes("P0300")))
        val before = file.text
        scanning.refresh(obdLink)
        assertEquals(before, file.text)
        assertEquals(1, saved.load().car(civic)!!.scans.size)
    }

    @Test
    fun theUsersFirstScanIsOfferedAgainOnceTheCallIsBackOnTheUsersCar() = runTest {
        saved.update { it.hear(pacifica, null, emptySet(), at(500), CarId("told")) }
        val scanning = scanning()
        scanning.onAdapter.callOnGuest()
        scanning.onAdapter.callOnOwnCar()
        scanning.refresh(obdLink)
        assertEquals(listOf(CarId("told")), assertIs<ScanState.NewCar>(scanning.state.value).couldBe.map { it.id })
    }

    @Test
    fun afterSwitchingBackTheAdapterIsStillInTheGuestCarUntilTheLinkDrops() = runTest {
        val radio = FakeRadio()
        radio.replies = healthyCar + vinReply(corollaVin) + ("03" to "43010300")
        val callUp = MutableStateFlow(true)
        val watch = guidedWatch(radio, callUp)
        civicInTheGarage()
        watch.callOnGuest()
        watch.scanning.read(obdLink, look)
        watch.callOnOwnCar()
        assertEquals(AdapterPlace.GuestCar, watch.adapterPlace())
        callUp.value = false
        runCurrent()
        assertEquals(AdapterPlace.GuestCar, watch.adapterPlace())
        radio.replies = healthyCar + vinReply(civicVin)
        radio.links.last().drop()
        runCurrent()
        assertEquals(AdapterPlace.NotReadYet, watch.adapterPlace())
        advanceTimeBy(1.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
    }

    @Test
    fun aCallAboutAGuestCarThatWasNeverReadLeavesTheAdapterInTheUsersCar() = runTest {
        val radio = FakeRadio()
        radio.replies = healthyCar + vinReply(civicVin)
        val watch = guidedWatch(radio)
        civicInTheGarage()
        watch.scanning.read(obdLink, civic)
        watch.callOnGuest()
        watch.callOnOwnCar()
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
    }

    private fun TestScope.guidedWatch(radio: FakeRadio, callUp: Flow<Boolean> = flowOf(true)) = CarWatch(
        backgroundScope,
        radio,
        saved,
        SavedHold(MemoryFile()),
        MutableStateFlow(true),
        appShown = flowOf(false),
        callUp = callUp,
        now = { at(1_000) },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
        decoder = { VinDecode.Decoded(pacifica, emptySet()) },
        drives = DriveBook(MemoryDriveFiles()),
    )
}
