package app.otto.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.garage.heldAdapter
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AdapterScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vLink = NearbyAdapter("22:33", "V-LINK")
    private val calls = mutableListOf<String>()
    private val actions = ScanActions(
        onStart = { calls += "start" },
        onPick = { calls += "use ${it.address}" },
        onFix = { calls += "fix $it" },
        onOpenAppSettings = { calls += "settings" },
        onDismiss = { calls += "dismiss" },
    )

    private fun show(link: LinkState = LinkState.Idle, scan: ScanState = ScanState.Idle) = compose.setContent {
        OttoTheme { AdapterScreen(link, link.heldAdapter, scan, actions, onForget = { calls += "forget" }, onBack = {}) }
    }

    @Test
    fun withNoAdapterItSaysHowToFindOne() {
        show()
        compose.onNodeWithText("No adapter yet. Plug one into the port under the dash, then find it.").assertExists()
        compose.onNodeWithText("Find adapters").performClick()
        assertEquals(listOf("start"), calls)
    }

    @Test
    fun theHeldAdapterShowsItsLinkAndCanBeForgotten() {
        show(LinkState.Connected(obdLink))
        compose.onNodeWithText("Connected to OBDLink CX").assertExists()
        compose.onNodeWithText("Forget").performClick()
        assertEquals(listOf("forget"), calls)
    }

    @Test
    fun aFoundAdapterIsUsedAndTheHeldOneIsMarkedInUse() {
        show(LinkState.Connected(obdLink), ScanState.Searching(listOf(obdLink, vLink), target = null))
        compose.onNode(hasText("In use")).assertExists()
        compose.onNode(hasText("OBDLink CX") and hasClickAction()).assertDoesNotExist()
        compose.onNodeWithText("Use").performClick()
        assertEquals(listOf("use 22:33"), calls)
    }

    @Test
    fun aSearchThatEndedKeepsItsAdaptersPickableAndCanSearchAgain() {
        show(scan = ScanState.Seen(listOf(vLink), target = null))
        compose.onNodeWithText("Looking for adapters. Keep the ignition on.").assertDoesNotExist()
        compose.onNodeWithText("Use").performClick()
        compose.onNodeWithText("Search again").performClick()
        assertEquals(listOf("use 22:33", "start"), calls)
    }

    @Test
    fun aFailedSearchSaysWhatWentWrong() {
        show(scan = ScanState.Failed(ScanProblem.BluetoothOff, target = null))
        compose.onNodeWithText("Bluetooth is off.").assertExists()
        compose.onNodeWithText("Turn on Bluetooth").performClick()
        assertEquals(listOf("fix BluetoothOff"), calls)
    }
}
