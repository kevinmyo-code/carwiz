package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.garage.heldAdapter
import app.otto.model.CarDetails
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AdapterScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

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

    private fun show(link: LinkState = LinkState.Idle, scan: ScanState = ScanState.Idle, car: SavedCar? = null) = compose.setContent {
        OttoTheme { AdapterScreen(link, link.heldAdapter, scan, actions, onForget = { calls += "forget" }, onBack = {}, car = car) }
    }

    private fun assertPort(text: String) = compose.onNodeWithText(text, substring = true).performScrollTo().assertExists()

    @Test
    fun aCarWithACheckedPortSaysWhereItIs() {
        show(car = truck)
        compose.onNodeWithText("Where to plug it in").assertExists()
        assertPort("On the 2017 Ford F-150, the port is ")
    }

    @Test
    fun aCarOttoHasNotCheckedGetsTheUsualSpot() {
        show(car = car("Odd").copy(told = CarDetails("Zastava", "Koral", 2001, null, null)))
        assertPort("Otto hasn't checked this car. It's usually under the dashboard on the driver's side")
    }

    @Test
    fun aCarOlderThanTheStandardPortSaysAnAdapterCannotReadIt() {
        show(car = car("Miata").copy(told = CarDetails("Mazda", "Miata", 1994, null, null)))
        assertPort("This car has no standard port. It has ")
    }

    @Test
    fun withoutTheCarsDetailsOrACarItSaysTheUsualSpot() {
        show(car = car("GTI"))
        assertPort("It's usually under the dashboard on the driver's side")
    }

    @Test
    fun withNoCarPickedItSaysTheUsualSpot() {
        show()
        assertPort("Under the dashboard on the driver's side")
    }

    @Test
    fun theAdaptersThatWorkShowTheirPriceAndOpenTheirListing() {
        show()
        compose.onNodeWithText("About $80. It can stay plugged in for weeks.").performScrollTo().assertExists()
        compose.onNodeWithText("Prices from December 2026.", substring = true).performScrollTo().assertExists()
        compose.onAllNodesWithText("View on Amazon")[0].performScrollTo().performClick()
        assertEquals("https://www.amazon.com/dp/B08NFLL3NT", shadowOf(compose.activity).nextStartedActivity.dataString)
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
