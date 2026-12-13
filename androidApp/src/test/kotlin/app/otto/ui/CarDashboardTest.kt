package app.otto.ui

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.obd.CodeMeaning
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.obd.SaeCodeMeanings
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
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
                units = Units.UsCustomary,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                callLive = callLive,
                onBack = {},
                onSwitch = { taps += "switch" },
                onRename = { taps += "rename $it" },
                onCall = { taps += "call" },
            )
        }
    }

    private fun find(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun known(car: SavedCar) = car.copy(
        vin = corollaVin,
        decode = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet()),
        odometers = OdometerReadings.of(OdometerReading(Miles(64_000), Clock.System.now() - 2.days, OdometerSource.Told)),
    )

    @Test
    fun theWideButtonCallsOttoAboutThisCar() {
        show(car("GTI", reads()))
        compose.onNodeWithText("Call Otto about GTI").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheWideButtonReturnsToIt() {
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
    fun theTitleShowsTheNameAndTheVin() {
        show(known(car("Corolla", reads())))
        compose.onNodeWithText("Corolla").assertExists()
        compose.onNodeWithText(corollaVin.value).assertExists()
    }

    @Test
    fun theHealthWordLeadsTheScreen() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)))
        compose.onNodeWithText("ENGINE LIGHT ON").assertExists()
        compose.onNodeWithText("2 active codes. Scanned", substring = true).assertExists()
    }

    @Test
    fun anUnscannedCarSaysSoAndShowsNoGauges() {
        show(car("Corolla"))
        compose.onNodeWithText("NOT SCANNED YET").assertExists()
        compose.onNodeWithText("LAST SCAN").assertDoesNotExist()
        find("Not scanned yet.")
    }

    @Test
    fun theGaugesShowTheCodesTheMonitorsAndTheLastScan() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        compose.onNode(hasText("CODES") and hasText("2")).assertExists()
        compose.onNode(hasText("MONITORS") and hasText("1/2")).assertExists()
        compose.onNode(hasContentDescription("1 of 2 ready")).assertExists()
        compose.onNode(hasText("LAST SCAN") and hasText("1") and hasText("day ago")).assertExists()
    }

    @Test
    fun aCarMissingDetailsCarriesTheMarker() {
        show(car("Corolla", reads()))
        compose.onNodeWithText("MISSING").assertExists()
        compose.onNodeWithText("Make, model, year, engine, fuel type, odometer").assertExists()
    }

    @Test
    fun aCarWithEveryDetailHasNoMarker() {
        show(known(car("Corolla", reads())))
        compose.onNodeWithText("ALL CLEAR").assertExists()
        compose.onNodeWithText("MISSING").assertDoesNotExist()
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
    fun eachCodeShowsItsKindAndItsMeaning() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        find("P0420")
        find("STORED")
        find("PENDING")
        find((SaeCodeMeanings.of(DtcCode.parse("P0420")!!) as CodeMeaning.Known).text)
    }

    @Test
    fun aFailedReadSaysSoInsteadOfNoCodes() {
        show(car("Corolla", reads(pending = Reading.NotRead.TimedOut)))
        find("Could not read the pending codes. Scan again.")
        compose.onNodeWithText("No codes.").assertDoesNotExist()
    }

    @Test
    fun cleanScanSaysNoCodes() {
        show(car("Corolla", reads()))
        find("No codes.")
    }

    @Test
    fun historyListsCodesFromEarlierScans() {
        show(car("Corolla", reads(stored = codes("P0442")), reads()))
        find("HISTORY")
        find("P0442")
    }

    @Test
    fun lastScanReadingsListTheMonitors() {
        show(car("Corolla", reads()))
        find("Evaporative system")
        find("NOT READY")
    }
}
