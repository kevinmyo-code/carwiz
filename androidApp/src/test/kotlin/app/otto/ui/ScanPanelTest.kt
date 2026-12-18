package app.otto.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
    fun noAdapterFoundSaysWhatACheapOnesListingMustSay() {
        show(ScanState.Failed(ScanProblem.NoAdapterFound, target = null))
        compose.onNodeWithText("Buying a cheap one? Check the listing says Bluetooth 4.0 or works with iPhone.").assertExists()
    }

    @Test
    fun otherProblemsLeaveOutTheListingCheck() {
        show(ScanState.Failed(ScanProblem.NoCar, target = null))
        compose.onNodeWithText("Buying a cheap one?", substring = true).assertDoesNotExist()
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
}
