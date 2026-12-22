package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SharedScanTest {
    private val catalyst = DtcCode.parse("P0420")!!
    private val lean = DtcCode.parse("P0171")!!
    private val catalystFrame = frame(catalyst)

    private fun frame(code: DtcCode) = FreezeFrame.Stored(code, mapOf(LivePid.EngineSpeed to Reading.Read(2150.0)), OxygenSensorLayout.Unknown)

    private fun scanWith(epochSeconds: Long, frame: Reading<FreezeFrame>?, vararg stored: String = arrayOf("P0420")) =
        scan(epochSeconds, carScan(stored = codes(*stored)).copy(freezeFrame = frame))

    private fun civic(vararg scans: Scan) = SavedCar(CarId("civic"), "Civic", civicVin, scans.toList())

    private fun SavedCar.shared(share: ScanShare = ScanShare()): SharedScan = assertNotNull(sharedScan(share))

    private fun guess(code: DtcCode, state: DiagnosisState = DiagnosisState.Open) =
        Diagnosis(at(1_500), null, setOf(code), listOf(RepairKind.ExhaustLeak, RepairKind.Catalyst), state)

    @Test
    fun aCarThatWasNeverScannedHasNothingToShare() {
        assertNull(civic().sharedScan(ScanShare()))
    }

    @Test
    fun theMechanicGetsTheCodesOfTheNewestScan() {
        val shared = civic(scanWith(1_000, null, "P0420"), scanWith(2_000, null, "P0171")).shared()
        assertEquals(at(2_000), shared.at)
        assertEquals(listOf(ActiveCode(lean, setOf(CodeKind.Stored))), shared.codes)
    }

    @Test
    fun codesThatDidNotReadAreNamedSoTheyDoNotLookClear() {
        val reads = carScan(stored = codes()).copy(pending = Reading.NotRead.TimedOut)
        val shared = civic(scan(1_000, reads)).shared()
        assertEquals(listOf(CodesNotRead(CodeKind.Pending, Reading.NotRead.TimedOut)), shared.codesNotRead)
        assertEquals(false, noCodes(shared.codes, shared.codesNotRead))
    }

    @Test
    fun theVinAndOttosGuessesStayOffUntilTheOwnerTurnsThemOn() {
        val car = civic(scanWith(1_000, null)).copy(diagnoses = listOf(guess(catalyst)))
        val hidden = car.shared()
        assertNull(hidden.vin)
        assertEquals(emptyList(), hidden.guesses)
        val shown = car.shared(ScanShare(vin = true, guesses = true))
        assertEquals(civicVin, shown.vin)
        assertEquals(listOf(OttosGuess(listOf(catalyst), listOf(RepairKind.ExhaustLeak, RepairKind.Catalyst), at(1_500))), shown.guesses)
    }

    @Test
    fun aGuessAboutCodesTheScanDidNotFindIsLeftOut() {
        val car = civic(scanWith(1_000, null)).copy(diagnoses = listOf(guess(lean)))
        assertEquals(emptyList(), car.lastScanGuesses())
    }

    @Test
    fun aGuessWhoseRepairIsLoggedIsLeftOut() {
        val fixed = DiagnosisState.Fixed(Fix(FixSource.Told(at(1_800)), RepairKind.Catalyst))
        assertEquals(emptyList(), civic(scanWith(1_000, null)).copy(diagnoses = listOf(guess(catalyst, state = fixed))).lastScanGuesses())
    }

    @Test
    fun theFrameOfTheScanIsShared() {
        val shared = civic(scanWith(1_000, Reading.Read(catalystFrame))).shared()
        assertEquals(SharedFrame.Stored(NewestFrame(catalystFrame, at(1_000))), shared.frame)
    }

    @Test
    fun aScanThatFoundNoFrameSharesNoOlderOne() {
        val car = civic(scanWith(1_000, Reading.Read(catalystFrame)), scanWith(2_000, Reading.Read(FreezeFrame.NoneStored)))
        assertEquals(SharedFrame.NoneStored, car.shared().frame)
    }

    @Test
    fun aScanThatDidNotReadTheFrameSharesTheOlderOneOfACodeTheCarStillHas() {
        val car = civic(scanWith(1_000, Reading.Read(catalystFrame)), scanWith(2_000, Reading.NotRead.TimedOut, "P0420", "P0171"))
        assertEquals(SharedFrame.Stored(NewestFrame(catalystFrame, at(1_000))), car.shared().frame)
    }

    @Test
    fun anOlderFrameFromBeforeAClearOrOfAGoneCodeIsNotShared() {
        val before = scanWith(1_000, Reading.Read(catalystFrame))
        val cameBack = civic(before, scanWith(2_000, Reading.NotRead.TimedOut)).copy(clears = listOf(CodeClear(at(1_500), listOf(catalyst), ClearEnd.Cleared, null)))
        assertEquals(SharedFrame.NotRead, cameBack.shared().frame)
        assertEquals(SharedFrame.NotRead, civic(before, scanWith(2_000, null, "P0171")).shared().frame)
    }

    @Test
    fun theMileageIsTheNewestKnownWhenTheScanReadNone() {
        val told = OdometerReading(Miles(93_342), at(900), OdometerSource.Told)
        assertEquals(told, civic(scanWith(1_000, null)).copy(odometers = OdometerReadings.None + told).shared().odometer)
    }
}
