package app.otto.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.obd.CodeMeaning
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.obd.SaeCodeMeanings
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarDashboardTest {
    @get:Rule
    val compose = createComposeRule()

    private var calls = 0

    private fun show(car: SavedCar) = compose.setContent {
        OttoTheme {
            CarDashboard(car, ScanState.Idle, ScanActions({}, {}, {}, {}, {}), onBack = {}, onRename = {}, onCall = { calls++ })
        }
    }

    private fun find(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    @Test
    fun callOttoStartsACallAboutThisCar() {
        show(car("GTI", reads()))
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(1, calls)
    }

    @Test
    fun headerShowsTheEngineLightTheActiveCodesAndTheMonitors() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)))
        compose.onNodeWithText("On").assertExists()
        compose.onNodeWithText("2 active").assertExists()
        compose.onNodeWithText("1 of 2").assertExists()
    }

    @Test
    fun eachCodeShowsItsKindAndItsMeaning() {
        show(car("Corolla", reads(stored = codes("P0420"), pending = codes("P0171"))))
        find("P0420")
        find("Stored")
        find("Pending")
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
        find("History")
        find("P0442")
    }

    @Test
    fun lastScanReadingsListTheMonitors() {
        show(car("Corolla", reads()))
        find("Evaporative system")
        find("Not ready")
    }
}
