package app.otto.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.VinDecode
import app.otto.garage.readTypedVin
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarDashboardTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show(car: SavedCar, callLive: Boolean = false) = compose.setContent {
        OttoTheme {
            CarDashboard(
                car = car,
                openIssues = emptyList(),
                photo = null,
                photoActions = CarPhotoActions({}, {}, {}),
                units = Units.UsCustomary,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                callLive = callLive,
                onBack = {},
                onSwitch = { taps += "switch" },
                onRename = { taps += "rename $it" },
                vinActions = VinActions(read = { Garage(listOf(car)).readTypedVin(car.id, it) }, onType = { taps += "vin $it" }),
                onMaintenance = { taps += "maintenance" },
                onCall = { taps += "call" },
                onAsk = {},
                onRepairAnswer = { _, _ -> },
                onLiveData = { taps += "live" },
                onCodes = { taps += "codes" },
                onShareScan = { taps += "share" },
                onDriveHistory = { taps += "drive history" },
                onGuides = { taps += "repair guides" },
                onOpenCode = { taps += "open ${it.value}" },
            )
        }
    }

    private fun find(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun meaning(code: String) = (CodeMeanings.of(DtcCode.parse(code)!!, null) as CodeMeaning.Known).text

    private fun known(car: SavedCar) = car.copy(
        vin = corollaVin,
        decode = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet()),
        odometers = OdometerReadings.of(OdometerReading(Miles(64_000), Clock.System.now() - 2.days, OdometerSource.Told)),
    )

    @Test
    fun howTheCarWasBuiltShowsOnlyOnceItsVinIsDecoded() {
        show(car("GTI", reads()))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("About this car"))
        compose.onNodeWithText("How it was built").assertDoesNotExist()
    }

    @Test
    fun howTheCarWasBuiltSitsAboveAboutThisCar() {
        show(builtTruck())
        find("About this car")
        assertTrue(compose.onNodeWithText("How it was built").fetchSemanticsNode().positionInRoot.y < compose.onNodeWithText("About this car").fetchSemanticsNode().positionInRoot.y)
    }

    @Test
    fun theCallPillCallsOttoAboutThisCar() {
        show(car("GTI", reads()))
        compose.onNodeWithText("About GTI").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheCallPillReturnsToIt() {
        show(car("GTI", reads()), callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun switchOpensTheGarage() {
        show(car("GTI", reads()))
        compose.onNodeWithText("Switch").performClick()
        assertEquals(listOf("switch"), taps)
    }

    @Test
    fun scanAndClearCodesOpensFromTheCar() {
        show(car("GTI", reads(stored = codes("P0171"))))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Scan and clear codes"))
        compose.onNodeWithText("Scan and clear codes").performClick()
        assertEquals(listOf("codes"), taps)
    }

    @Test
    fun liveDataOpensFromTheCar() {
        show(car("GTI", reads()))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Live data"))
        compose.onNodeWithText("Live data").performClick()
        assertEquals(listOf("live"), taps)
    }

    @Test
    fun theTitleShowsTheNameAndTheVin() {
        show(known(car("Corolla", reads())))
        compose.onNodeWithText("Corolla").assertExists()
        compose.onNodeWithText(corollaVin.value).assertExists()
    }

    @Test
    fun theHealthWordLeadsTheScreen() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNodeWithText("2 active codes. Scanned", substring = true).assertExists()
    }

    @Test
    fun anUnscannedCarSaysSoAndShowsNoStats() {
        show(car("Corolla").drivenTo(64_000))
        compose.onNodeWithText("Not scanned yet").assertExists()
        compose.onNodeWithText("Monitors").assertDoesNotExist()
        compose.onNodeWithText("Odometer", substring = true).assertDoesNotExist()
        find("Not scanned yet.")
    }

    @Test
    fun theStatusBlockShowsTheCodesTheMonitorsAndTheOdometer() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))).drivenTo(84_210))
        compose.onNode(hasText("Codes") and hasText("2")).assertExists()
        compose.onNode(hasText("Monitors") and hasText("1 of 2")).assertExists()
        compose.onNode(hasText("Odometer, mi") and hasText("84,210")).assertExists()
    }

    @Test
    fun theStatusBlockOfACarStillCheckingItselfSaysToDriveAndScanAgain() {
        show(car("Corolla", justCleared()))
        compose.onNodeWithText("No codes so far").assertExists()
        compose.onNodeWithText("3 of 7 monitors are ready. Drive for a few days, then scan again.", substring = true).assertExists()
        compose.onNodeWithText("All clear").assertDoesNotExist()
    }

    @Test
    fun tappingACodeOpensItsFreezeFrame() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        find("P0171")
        compose.onNode(hasText("P0171") and hasClickAction()).performClick()
        assertEquals(listOf("open P0171"), taps)
    }

    @Test
    fun theStatusBlockOnTheCarScreenOpensNothing() {
        show(car("Corolla", reads(stored = codes("P0420"), engineLight = true)))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNode(hasText("Engine light on") and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun aCarMissingDetailsCarriesTheMarker() {
        show(car("Corolla", reads()))
        compose.onNodeWithText("Missing").assertExists()
        compose.onNodeWithText("Make, model, year, engine, fuel type, odometer").assertExists()
    }

    @Test
    fun aCarWithEveryDetailHasNoMarker() {
        show(known(car("Corolla", reads())))
        compose.onNodeWithText("All clear").assertExists()
        compose.onNodeWithText("Missing").assertDoesNotExist()
    }

    @Test
    fun theVinDetailsShowWhatTheVinGave() {
        show(known(car("Corolla", reads())))
        find("TOYOTA")
        find("1.8 L, 4 cylinders")
        find("From the VIN")
    }

    @Test
    fun renamingAsksForTheNewNameInASheet() {
        show(car("Corolla", reads()))
        find("Rename")
        compose.onNodeWithText("Rename").performClick()
        compose.onNode(hasSetTextAction() and hasText("Name")).performTextReplacement("Daily ")
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("rename Daily"), taps)
    }

    @Test
    fun aVinTypedOnTheCarScreenIsSavedAndTheSheetCloses() {
        show(car("Old Jeep", reads().copy(vin = Reading.NotRead.NoData)))
        find("Type the VIN")
        compose.onNodeWithText("Type the VIN").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("2T1BURHE0JC000001")
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("vin 2T1BURHE0JC000001"), taps)
        compose.onNodeWithText("Save").assertDoesNotExist()
    }

    @Test
    fun theMaintenanceRowOpensMaintenanceAndTheCarScreenAddsNoEntry() {
        show(car("Corolla", reads()))
        find("Maintenance and logbook")
        compose.onNodeWithText("Maintenance and logbook").performClick()
        assertEquals(listOf("maintenance"), taps)
        compose.onNodeWithText("Add a logbook entry").assertDoesNotExist()
    }

    @Test
    fun eachCodeShowsItsKindAndItsMeaning() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        find("P0420")
        find("Stored")
        find("Pending")
        find(meaning("P0420"))
    }

    @Test
    fun aMakerCodeShowsTheMeaningFromTheMakersPublicList() {
        show(known(car("Corolla", reads(stored = codes("P1100"), pending = codes("P1999")))))
        find("BARO Sensor Circuit Malfunction. From a public Toyota code list.")
        find("A maker-specific code that Otto's list doesn't cover. Ask Otto what it means on your car.")
    }

    @Test
    fun aCodeInNoListSaysItMayBeMakerSpecific() {
        show(car("Corolla", reads(stored = codes("P0000"))))
        find("No generic meaning. It may be a maker-specific code.")
    }

    @Test
    fun aFailedReadSaysSoInsteadOfNoCodes() {
        show(car("Corolla", reads(pending = Reading.NotRead.TimedOut)))
        find("Could not read the pending codes. Scan again.")
        compose.onNodeWithText("No codes.").assertDoesNotExist()
    }

    @Test
    fun theDriveHistoryRowOpensTheDriveHistory() {
        show(car("Corolla", reads()))
        find("Drive history")
        compose.onNodeWithText("Drive history").performClick()
        assertEquals(listOf("drive history"), taps)
    }

    @Test
    fun cleanScanSaysNoCodes() {
        show(car("Corolla", reads()))
        find("No codes.")
    }

    @Test
    fun historyListsCodesFromEarlierScansWithTheDayLastSeen() {
        val car = car("Corolla", reads(stored = codes("P0442")), reads())
        show(car)
        find("History")
        find("P0442")
        find(meaning("P0442"))
        find(dayText(car.scans.first().at))
    }

    @Test
    fun lastScanReadingsListTheMonitors() {
        show(car("Corolla", reads()))
        find("Evaporative system")
        find("Not ready")
    }
}
