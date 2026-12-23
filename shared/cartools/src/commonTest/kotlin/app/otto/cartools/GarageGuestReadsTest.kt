package app.otto.cartools

import app.otto.garage.ActiveCode
import app.otto.garage.Garage
import app.otto.garage.GuidedStep
import app.otto.garage.LookupProblem
import app.otto.garage.NearbyAdapter
import app.otto.garage.Scan
import app.otto.garage.ScanProblem
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DecodeWarning
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.CarOdometer
import app.otto.obd.ClearedCount
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import app.otto.obd.SinceCodesCleared
import app.otto.voice.AdapterSeen
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import app.otto.voice.GuestCar
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestOdometer
import app.otto.voice.GuestRead
import app.otto.voice.GuestReason
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.MeaningSource
import app.otto.voice.Measured
import app.otto.voice.MonitorTally
import app.otto.voice.OttoBrief
import app.otto.voice.PhoneKind
import app.otto.voice.Recall
import app.otto.voice.SetupStop
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.car
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.ModelRecord
import app.otto.voice.check.foundCodes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GarageGuestReadsTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val pacifica = CarDetails("Chrysler", "Pacifica", 2019, null, null)
    private val p0300 = DtcCode.parse("P0300")!!
    private val vin = "2C4RC1BG0KR000001"
    private val reads = CarScan(
        Reading.Read(Vin.parse(vin)!!),
        Reading.Read(listOf(p0300)),
        Reading.Read(emptyList()),
        Reading.Read(emptyList()),
        Reading.NotRead.NoData,
        odometer = null,
    )
    private val garage = Garage().add(CarId("accord"), "Accord")

    private val asked = mutableListOf<SinceClearedAsk>()
    private val sinceCleared = SinceCodesCleared(warmUps = Reading.Read(ClearedCount(3, atLeast = false)), kilometres = Reading.Read(ClearedCount(12, atLeast = false)))
    private val readiness = Readiness(
        checkEngineLightOn = false,
        storedCodeCount = 0,
        monitors = mapOf(Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Incomplete, Monitor.EvaporativeSystem to MonitorState.Incomplete),
    )

    private suspend fun read(step: GuidedStep, checklist: GuestChecklist = GuestChecklist.None): GuestRead =
        guestReads(step = { step }).read(checklist)

    private fun guestReads(
        garage: Garage = this.garage,
        step: () -> GuidedStep = { error("this test reads no car") },
        decoder: VinDecoder = VinDecoder { error("this test looks up no VIN") },
    ) = GarageGuestReads(
        GarageAdapterSetup(BluetoothRequest(), PhoneKind.Android, { null }) { error("a guest read never connects the user's car") },
        { garage },
        { Units.UsCustomary },
        { _, ask -> step().also { asked += ask } },
        {},
        {},
        { false },
        { false },
        decoder,
    )

    private suspend fun lookedUp(decode: VinDecode): VinLookup =
        assertIs<GuestVin.LookedUp>(guestReads(decoder = { decode }).lookUp(Vin.parse(vin)!!)).also { assertEquals(Vin.parse(vin), it.vin) }.lookup

    private suspend fun looked(reads: CarScan, checklist: GuestChecklist): GuestScan =
        assertIs<GuestRead.Read>(read(GuidedStep.Looked(obdLink, Scan(Instant.parse("2026-12-14T15:00:00Z"), reads), VinDecode.Decoded(pacifica, emptySet())), checklist)).scan

    @Test
    fun aPrePurchaseReadAsksTheScanForTheSinceClearedReadsAndAnyOtherGuestDoesNot() = runTest {
        looked(reads, GuestChecklist.PrePurchase)
        looked(reads, GuestChecklist.None)
        assertEquals(listOf(SinceClearedAsk.Read, SinceClearedAsk.Skip), asked)
    }

    @Test
    fun aScanWithTheSinceClearedReadsBecomesThePrePurchaseRead() = runTest {
        val buying = reads.copy(permanent = Reading.Read(listOf(p0300)), readiness = Reading.Read(readiness), sinceCleared = sinceCleared)
        val read = assertNotNull(looked(buying, GuestChecklist.PrePurchase).prePurchase)
        assertEquals(listOf("P0300"), read.permanent?.map { it.code })
        assertEquals(Measured.Value(12.0), read.kilometresSinceCleared)
        assertEquals(Measured.Value(3.0), read.warmUpsSinceCleared)
        assertEquals(MonitorTally(incomplete = 2, supported = 3), read.monitors)
    }

    @Test
    fun aGuestsF150IsKnownAsTheEcoBoostByItsVin() = runTest {
        val truck = VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline), emptySet())
        val scan = Scan(Instant.parse("2026-12-14T15:00:00Z"), reads.copy(vin = Reading.Read(Vin.parse("1FTEW1EG0GZ000000")!!)))
        val guest = assertIs<GuestRead.Read>(read(GuidedStep.Looked(obdLink, scan, truck))).scan
        assertEquals(Induction.Turbocharged, (guest.vin?.decoded?.engine as Engine.Combustion).induction)
    }

    @Test
    fun aCountAtItsCapStaysAtLeast() = runTest {
        val capped = reads.copy(sinceCleared = SinceCodesCleared(Reading.Read(ClearedCount(255, atLeast = true)), Reading.Read(ClearedCount(65_535, atLeast = true))))
        val read = assertNotNull(looked(capped, GuestChecklist.PrePurchase).prePurchase)
        assertEquals(Measured.Value(65_535.0, atLeast = true), read.kilometresSinceCleared)
        assertEquals(Measured.Value(255.0, atLeast = true), read.warmUpsSinceCleared)
    }

    @Test
    fun sinceClearedPidsTheCarDoesNotSupportAreNotReadNeverZero() = runTest {
        val unsupported = reads.copy(sinceCleared = SinceCodesCleared(Reading.NotRead.NoData, Reading.NotRead.NoData))
        val read = assertNotNull(looked(unsupported, GuestChecklist.PrePurchase).prePurchase)
        val notRead = Measured.Failed("the car's computer did not answer that request; it may not support it")
        assertEquals(notRead, read.kilometresSinceCleared)
        assertEquals(notRead, read.warmUpsSinceCleared)
    }

    @Test
    fun aScanWithoutTheSinceClearedReadsHasNoPrePurchaseRead() = runTest {
        assertNull(looked(reads, GuestChecklist.None).prePurchase)
    }

    @Test
    fun theOdometerComesFromTheScanAndACarWithoutOneIsNotReadNeverZero() = runTest {
        assertEquals(GuestOdometer.Kilometres(98_548.0), looked(reads.copy(odometer = Reading.Read(CarOdometer.Kilometres(98_548.0))), GuestChecklist.None).odometer)
        assertEquals(GuestOdometer.NotReported, looked(reads.copy(odometer = Reading.Read(CarOdometer.NotSupported)), GuestChecklist.None).odometer)
        assertEquals(GuestOdometer.NotRead("the scan did not read the odometer"), looked(reads, GuestChecklist.None).odometer)
    }

    @Test
    fun theVinNeverReachesTheGuestScanOrTheFacts() = runTest {
        val buying = reads.copy(readiness = Reading.Read(readiness), sinceCleared = sinceCleared, odometer = Reading.Read(CarOdometer.Kilometres(98_548.0)))
        val scan = looked(buying, GuestChecklist.PrePurchase)
        val guest = CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Buying).scanned(scan))
        val facts = OttoBrief.facts(guest, AdapterSeen.ConnectedNow("OBDLink CX"), "", Recall.Off, Units.UsCustomary, TimeZone.UTC)
        assertTrue("Lead with this" in facts, facts)
        assertFalse(vin in facts || vin in scan.toString(), facts)
    }

    @Test
    fun aLookedScanBecomesTheGuestScanWithItsDecodedCar() = runTest {
        val scan = assertIs<GuestRead.Read>(read(GuidedStep.Looked(obdLink, Scan(Instant.parse("2026-12-14T15:00:00Z"), reads), VinDecode.Decoded(pacifica, emptySet())))).scan
        assertEquals(GuestVin.LookedUp(Vin.parse(vin)!!, VinLookup.Decoded(pacifica)), scan.vin)
        assertEquals(listOf("P0300"), scan.codes?.map { it.code })
        assertEquals(listOf("readiness monitors (the car's computer did not answer that request; it may not support it)"), scan.notRead)
    }

    @Test
    fun aGuestMakerCodeReadsTheListOfTheMakeItsVinDecodedTo() = runTest {
        val scan = looked(reads.copy(stored = Reading.Read(listOf(DtcCode.parse("P1390")!!)), sinceCleared = sinceCleared), GuestChecklist.PrePurchase)
        val chrysler = CarCode(
            "P1390",
            "Timing Belt Skipped One Tooth or More (Chrysler maker code, from a public list)",
            source = MeaningSource.MakerList,
        )
        assertEquals(listOf(chrysler), scan.codes)
        assertEquals(listOf(chrysler), scan.prePurchase?.stored)
    }

    @Test
    fun aGuestReadFiledOnAGarageCarNamesThatCar() = runTest {
        val step = GuidedStep.OwnCar(obdLink, CarId("accord"), listOf(ActiveCode(p0300, setOf(CodeKind.Stored))))
        assertEquals("Accord", assertIs<GuestRead.OwnCar>(read(step)).car)
    }

    @Test
    fun aGuestReadThatStopsGivesTheSameStopAsAConnect() = runTest {
        assertEquals(GuestRead.Stopped(SetupStop.CarSilent), read(GuidedStep.Stopped(ScanProblem.NoCar)))
    }

    @Test
    fun eachWayAVinLookupEndsStaysItsOwnOutcome() = runTest {
        assertEquals(VinLookup.Decoded(pacifica), lookedUp(VinDecode.Decoded(pacifica, emptySet())))
        val doubtful = setOf(DecodeWarning.CheckDigitWrong)
        assertEquals(VinLookup.Decoded(pacifica, doubtful), lookedUp(VinDecode.Decoded(pacifica, doubtful)))
        assertEquals(VinLookup.UnknownVin, lookedUp(VinDecode.UnknownVin))
        assertEquals(VinLookup.Failed(VinLookupProblem.Unreachable), lookedUp(VinDecode.Failed(LookupProblem.Unreachable)))
        assertEquals(VinLookup.Failed(VinLookupProblem.BadAnswer), lookedUp(VinDecode.Failed(LookupProblem.BadAnswer)))
    }

    @Test
    fun aVinThatIsAlreadyInTheGarageIsTheUsersOwnCarAndIsNotLookedUp() = runTest {
        val withPacifica = garage.add(CarId("pacifica"), "Family van", Vin.parse(vin))
        assertEquals(GuestVin.OwnCar(CarId("pacifica"), "Family van"), guestReads(withPacifica).lookUp(Vin.parse(vin)!!))
    }

    @Test
    fun aScanWhoseVinCouldNotBeLookedUpKeepsTheVinAndTheReason() = runTest {
        val scan = Scan(Instant.parse("2026-12-14T15:00:00Z"), reads)
        val guest = assertIs<GuestRead.Read>(read(GuidedStep.Looked(obdLink, scan, VinDecode.Failed(LookupProblem.Unreachable)))).scan
        assertEquals(GuestVin.LookedUp(Vin.parse(vin)!!, VinLookup.Failed(VinLookupProblem.Unreachable)), guest.vin)
    }

    @Test
    fun aScanThatGotNoVinHasNone() = runTest {
        val scan = Scan(Instant.parse("2026-12-14T15:00:00Z"), reads.copy(vin = Reading.NotRead.NoData))
        assertNull(assertIs<GuestRead.Read>(read(GuidedStep.Looked(obdLink, scan, null))).scan.vin)
    }

    @Test
    fun aPendingCodeNeverHidesThatTheStoredCodesWereNotRead() = runTest {
        val scan = looked(reads.copy(stored = Reading.NotRead.TimedOut, pending = Reading.Read(listOf(p0300))), GuestChecklist.None)
        val check = CarCheck.Known(0, GuestCar(CarDetails.None, GuestReason.Buying, scan), ModelRecord.CarUnknown)
        assertEquals(CheckHeadline.CodesNotRead, check.headline)
        assertEquals(listOf("P0300"), scan.foundCodes?.map { it.code })
    }
}
