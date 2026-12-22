package app.otto.cartools

import app.otto.garage.ActiveCode
import app.otto.garage.Garage
import app.otto.garage.GuidedStage
import app.otto.garage.GuidedStep
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanProblem
import app.otto.garage.SearchCut
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.voice.CarCode
import app.otto.voice.MeaningSource
import app.otto.voice.PhoneKind
import app.otto.voice.SetupResult
import app.otto.voice.SetupStage
import app.otto.voice.SetupStop
import app.otto.voice.TOOL_TIMEOUT_MS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.runTest

class GarageAdapterSetupTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val asked = mutableListOf<Duration>()
    private val bluetooth = BluetoothRequest()
    private val garage = Garage(listOf(SavedCar(CarId("outlander"), "Outlander", null, emptyList(), told = CarDetails("MITSUBISHI", "Outlander", 2022, null, Fuel.Gasoline))))

    private var phone = PhoneKind.Android

    private suspend fun result(step: GuidedStep): SetupResult = GarageAdapterSetup(bluetooth, phone, { garage }) { within -> step.also { asked += within } }.connect()

    @Test
    fun aFirstReadGivesTheAdapterNameAndEachCodeWithItsMeaning() = runTest {
        val p0133 = ActiveCode(DtcCode.parse("P0133")!!, setOf(CodeKind.Stored))
        assertEquals(
            SetupResult.Connected("OBDLink CX", listOf(CarCode("P0133", "O2 Sensor Circuit Slow Response Bank 1 Sensor 1"))),
            result(GuidedStep.FirstRead(obdLink, listOf(p0133), CarId("gti"))),
        )
    }

    @Test
    fun aFirstReadGivesAMakerCodeTheTitleFromTheListOfTheCarsMake() = runTest {
        val p1390 = ActiveCode(DtcCode.parse("P1390")!!, setOf(CodeKind.Stored))
        val outlander = CarCode("P1390", "Timing Belt Skipped One Tooth Or More (Mitsubishi maker code, from a public list)", source = MeaningSource.MakerList)
        assertEquals(SetupResult.Connected("OBDLink CX", listOf(outlander)), result(GuidedStep.FirstRead(obdLink, listOf(p1390), CarId("outlander"))))
    }

    @Test
    fun aFirstReadThatMovedTheCallNamesTheCarItMovedTo() = runTest {
        val outlander = CarId("outlander")
        assertEquals(SetupResult.Connected("OBDLink CX", emptyList(), switchedTo = "Outlander"), result(GuidedStep.FirstRead(obdLink, emptyList(), outlander, switchedCar = true)))
        assertEquals(SetupResult.Connected("OBDLink CX", emptyList()), result(GuidedStep.FirstRead(obdLink, emptyList(), outlander)))
    }

    @Test
    fun aReadThatWaitsForTheUserToNameTheCarNeedsAName() = runTest {
        assertEquals(SetupResult.NeedsName(null, emptyList()), result(GuidedStep.NeedsName(NearbyAdapter("00:22", null), emptyList())))
    }

    @Test
    fun aNewCarWhoseCodesWereNotReadStillNeedsANameRatherThanStopping() = runTest {
        assertEquals(SetupResult.NeedsName("OBDLink CX", codes = null), result(GuidedStep.NeedsName(obdLink, codes = null)))
        assertEquals(SetupResult.NeedsName(null, codes = null), result(GuidedStep.NeedsName(adapter = null, codes = null)))
    }

    @Test
    fun aReadWithoutTheCodesIsAStopNotAConnection() = runTest {
        assertEquals(SetupResult.Stopped(SetupStop.CodesNotRead), result(GuidedStep.CodesNotRead(obdLink)))
    }

    @Test
    fun nearbyDevicesWithNoLikelyAdapterAreTheirOwnStop() = runTest {
        assertEquals(SetupResult.Stopped(SetupStop.NoneNamedLikeAnAdapter), result(GuidedStep.NoneLikely(seen = 3)))
    }

    @Test
    fun eachScanProblemBecomesTheStopOttoExplains() = runTest {
        val stops = mapOf(
            ScanProblem.NotAllowed to SetupStop.PermissionMissing,
            ScanProblem.BluetoothOff to SetupStop.BluetoothOff,
            ScanProblem.LocationOff to SetupStop.LocationOff,
            ScanProblem.NoAdapterFound to SetupStop.NoAdapterFound,
            ScanProblem.CouldNotConnect to SetupStop.CouldNotConnect,
            ScanProblem.NotAnAdapter to SetupStop.NotAnAdapter,
            ScanProblem.AdapterSilent to SetupStop.AdapterSilent,
            ScanProblem.NoCar to SetupStop.CarSilent,
            ScanProblem.NewStandard to SetupStop.NewStandard,
            ScanProblem.LinkLost to SetupStop.LinkLost,
            ScanProblem.Paused to SetupStop.Paused,
        )
        assertEquals(ScanProblem.entries.toSet(), stops.keys)
        stops.forEach { (problem, stop) -> assertEquals(SetupResult.Stopped(stop), result(GuidedStep.Stopped(problem)), "$problem") }
        stops.forEach { (problem, stop) -> assertEquals(ReadTrouble.Problem(problem), stop.trouble) }
    }

    @Test
    fun aMissingPermissionAsksTheCallScreenToShowThePrompt() = runTest {
        assertEquals(BluetoothAsk.Nothing, bluetooth.ask.value)
        assertEquals(SetupResult.Stopped(SetupStop.PermissionMissing), result(GuidedStep.Stopped(ScanProblem.NotAllowed)))
        assertEquals(BluetoothAsk.Prompt, bluetooth.ask.value)
    }

    @Test
    fun aSecondMissingPermissionWhileThePromptIsUpStillSendsTheUserToThePrompt() = runTest {
        result(GuidedStep.Stopped(ScanProblem.NotAllowed))
        bluetooth.prompted()
        assertEquals(SetupResult.Stopped(SetupStop.PermissionMissing), result(GuidedStep.Stopped(ScanProblem.NotAllowed)))
        assertEquals(BluetoothAsk.Showing, bluetooth.ask.value)
    }

    @Test
    fun aPermissionTurnedDownForGoodSendsOttoToTheAppSettingsInsteadOfThePrompt() = runTest {
        bluetooth.answered(BluetoothAccess.InSettings)
        assertEquals(SetupResult.Stopped(SetupStop.PermissionInAndroidSettings), result(GuidedStep.Stopped(ScanProblem.NotAllowed)))
        assertEquals(BluetoothAsk.InSettings, bluetooth.ask.value)
    }

    @Test
    fun aPermissionTurnedDownForGoodOnTheIphoneNamesTheIphonesSettings() = runTest {
        phone = PhoneKind.Iphone
        bluetooth.answered(BluetoothAccess.InSettings)
        assertEquals(SetupResult.Stopped(SetupStop.PermissionInIphoneSettings), result(GuidedStep.Stopped(ScanProblem.NotAllowed)))
    }

    @Test
    fun aSearchCutShortByTheAppSaysWhatTookOver() = runTest {
        assertEquals(SetupResult.Stopped(SetupStop.SearchReplaced), result(GuidedStep.CutShort(SearchCut.NewSearch)))
        assertEquals(SetupResult.Stopped(SetupStop.PickedInTheApp), result(GuidedStep.CutShort(SearchCut.Read)))
        assertEquals(SetupResult.Stopped(SetupStop.SearchDismissed), result(GuidedStep.CutShort(SearchCut.Dismissed)))
    }

    @Test
    fun aSetupStillRunningSaysWhichStageItIsIn() = runTest {
        assertEquals(SetupResult.StillTrying(SetupStage.Searching), result(GuidedStep.StillTrying(GuidedStage.Searching)))
        assertEquals(SetupResult.StillTrying(SetupStage.Reading), result(GuidedStep.StillTrying(GuidedStage.Reading)))
    }

    @Test
    fun theSetupWaitsLessThanTheToolTimeoutSoOttoHearsWhereItIs() = runTest {
        result(GuidedStep.StillTrying(GuidedStage.Searching))
        assertTrue(asked.single() < TOOL_TIMEOUT_MS.milliseconds, "$asked")
    }

    @Test
    fun aReadCutByAPauseIsNotReportedAsADroppedConnection() = runTest {
        val stop = (result(GuidedStep.Stopped(ScanProblem.Paused)) as SetupResult.Stopped).reason
        assertEquals(SetupStop.Paused, stop)
        assertTrue("dropped" !in stop.nextStep)
    }
}
