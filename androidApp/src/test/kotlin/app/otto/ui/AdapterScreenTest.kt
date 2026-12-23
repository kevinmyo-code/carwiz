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

    private fun show(link: LinkState = LinkState.Idle, scan: ScanState = ScanState.Idle, car: SavedCar? = null, held: NearbyAdapter? = link.heldAdapter, notificationsOff: Boolean = false) = compose.setContent {
        OttoTheme { AdapterScreen(link, held, scan, actions, onForget = { calls += "forget" }, onShareLog = { calls += "share log" }, onBack = {}, car = car, notificationsOff = notificationsOff) }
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

    @Test
    fun aReconnectingLinkSaysItWaitsForTheAdapterAndCanBeForgotten() {
        show(LinkState.Reconnecting(obdLink, attempt = 3))
        compose.onNodeWithText("Waiting for OBDLink CX. Otto connects when it is in range.").assertExists()
        compose.onNodeWithText("Connected", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Forget").performClick()
        assertEquals(listOf("forget"), calls)
    }

    @Test
    fun anAsleepLinkSaysOttoStoppedLookingAndNeedsNoNotificationNotice() {
        show(LinkState.Asleep(obdLink), notificationsOff = true)
        compose.onNodeWithText("Otto stopped looking for OBDLink CX to save battery. It looks again when you open the app, call, or scan.").assertExists()
        compose.onNodeWithText("Notifications are off", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Forget").assertExists()
    }

    @Test
    fun aLostLinkSaysWhyAndHasNothingToForgetOrToNotify() {
        show(LinkState.Lost(NearbyAdapter("00:22", null), ScanProblem.NotAnAdapter), held = null, notificationsOff = true)
        compose.onNodeWithText("Not connected to 00:22").assertExists()
        compose.onNodeWithText("That device is not an OBD adapter.").assertExists()
        compose.onNodeWithText("Forget").assertDoesNotExist()
        compose.onNodeWithText("Notifications are off", substring = true).assertDoesNotExist()
    }

    @Test
    fun aLostLinkThatIsStillSavedCanBeForgotten() {
        show(LinkState.Lost(obdLink, ScanProblem.NotAllowed), held = obdLink)
        compose.onNodeWithText("Forget").performClick()
        assertEquals(listOf("forget"), calls)
    }

    @Test
    fun aHeldLinkWithNotificationsOffSaysItKeepsGoingUnseen() {
        show(LinkState.Connected(obdLink), notificationsOff = true)
        compose.onNodeWithText("Notifications are off", substring = true).assertExists()
    }

    @Test
    fun theDebugLogCanBeShared() {
        show()
        compose.onNodeWithText("Share debug log").performScrollTo().performClick()
        assertEquals(listOf("share log"), calls)
    }
}
