package app.otto.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScanPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions = ScanActions(
        onStart = { calls += "start" },
        onPick = { calls += "pick ${it.address}" },
        onFix = { calls += "fix $it" },
        onOpenAppSettings = { calls += "settings" },
        onDismiss = { calls += "dismiss" },
    )

    private fun show(state: ScanState) = compose.setContent {
        OttoTheme { ScanPanel(state, actions) }
    }

    @Test
    fun failedScanSaysWhatWentWrongAndWhatToTry() {
        show(ScanState.Failed(ScanProblem.NoCar, target = null))
        compose.onNodeWithText("The adapter could not reach the car.").assertExists()
        compose.onNodeWithText("Turn the ignition on. The engine can stay off. Then try again.").assertExists()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf("start"), calls)
    }

    @Test
    fun carOfTheNewStandardOffersNoRetry() {
        show(ScanState.Failed(ScanProblem.NewStandard, target = null))
        compose.onNodeWithText("This car uses the newer OBD standard, OBD on UDS. Otto cannot read it yet.").assertExists()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun missingPermissionOffersToAllowIt() {
        show(ScanState.Failed(ScanProblem.NotAllowed, target = null))
        compose.onNodeWithText("Allow").performClick()
        compose.onNodeWithText("App settings").performClick()
        assertEquals(listOf("fix NotAllowed", "settings"), calls)
    }

    @Test
    fun bluetoothOffOffersToTurnItOn() {
        show(ScanState.Failed(ScanProblem.BluetoothOff, target = null))
        compose.onNodeWithText("Turn on Bluetooth").performClick()
        assertEquals(listOf("fix BluetoothOff"), calls)
    }

    @Test
    fun searchListsAdaptersAndPickingOneScansIt() {
        show(ScanState.Searching(listOf(NearbyAdapter("00:11", "OBDLink CX"), NearbyAdapter("22:33", null)), target = null))
        compose.onNodeWithText("Unnamed device").assertExists()
        compose.onNodeWithText("OBDLink CX").performClick()
        assertEquals(listOf("pick 00:11"), calls)
    }

    @Test
    fun readingNamesTheAdapter() {
        show(ScanState.ReadingCar(NearbyAdapter("00:11", "OBDLink CX"), target = null))
        compose.onNodeWithText("Reading the VIN, codes and monitors with OBDLink CX. Keep the ignition on.").assertExists()
    }

    @Test
    fun newCarIsAddedUnderTheNameTyped() {
        val added = mutableListOf<String>()
        compose.setContent {
            OttoTheme { NewCarSheet(corollaVin, onAdd = { added += it }, onDismiss = {}) }
        }
        compose.onNodeWithText("Add").assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText("Name")).performTextInput("Mum's Corolla ")
        compose.onNodeWithText("Add").performClick()
        assertEquals(listOf("Mum's Corolla"), added)
    }
}
