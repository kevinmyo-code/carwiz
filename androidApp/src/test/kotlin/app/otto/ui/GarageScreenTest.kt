package app.otto.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.LinkState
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
class GarageScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val garage = Garage(
        cars = listOf(
            car("Daily driver", reads()),
            car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)),
            car("Weekend truck"),
        ),
        selected = CarId("Daily driver"),
    )
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val opened = mutableListOf<CarId>()
    private val deleted = mutableListOf<CarId>()
    private var shared = 0
    private var disconnected = 0

    private fun show(link: LinkState = LinkState.Idle, notificationsOff: Boolean = false) = compose.setContent {
        OttoTheme {
            GarageScreen(
                garage = garage,
                link = link,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                onOpen = { opened += it },
                onDelete = { deleted += it },
                onAdd = {},
                onShareLog = { shared++ },
                onDisconnect = { disconnected++ },
                onSettings = {},
                notificationsOff = notificationsOff,
            )
        }
    }

    @Test
    fun eachCarShowsItsHealthInOneLine() {
        show()
        compose.onNodeWithText("All clear. Scanned", substring = true).assertExists()
        compose.onNodeWithText("Engine light on. 2 codes").assertExists()
        compose.onNodeWithText("Not scanned yet").assertExists()
    }

    @Test
    fun tappingACarOpensIt() {
        show()
        compose.onNodeWithContentDescription("Open Mum's Corolla").performClick()
        assertEquals(listOf(CarId("Mum's Corolla")), opened)
    }

    @Test
    fun deletingACarAsksFirst() {
        show()
        compose.onNodeWithContentDescription("Delete Weekend truck").performClick()
        assertEquals(emptyList(), deleted)
        compose.onNodeWithText("Delete Weekend truck?").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf(CarId("Weekend truck")), deleted)
    }

    @Test
    fun theDebugLogCanBeShared() {
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Share debug log"))
        compose.onNodeWithText("Share debug log").performClick()
        assertEquals(1, shared)
    }

    @Test
    fun anOpenLinkShowsWhichAdapterIsConnected() {
        show(LinkState.Connected(obdLink))
        compose.onNodeWithText("Connected to OBDLink CX").assertExists()
    }

    @Test
    fun aDroppedLinkShowsTheReconnectTry() {
        show(LinkState.Reconnecting(obdLink, attempt = 3))
        compose.onNodeWithText("Connection to OBDLink CX dropped. Reconnecting, try 3.").assertExists()
    }

    @Test
    fun aLostLinkSaysWhy() {
        show(LinkState.Lost(NearbyAdapter("00:22", null), ScanProblem.NotAnAdapter))
        compose.onNodeWithText("Not connected to 00:22").assertExists()
        compose.onNodeWithText("That device is not an OBD adapter.").assertExists()
    }

    @Test
    fun aHeldLinkCanBeDisconnected() {
        show(LinkState.Reconnecting(obdLink, attempt = 1))
        compose.onNodeWithText("Disconnect").performClick()
        assertEquals(1, disconnected)
    }

    @Test
    fun aLostLinkHasNothingToDisconnect() {
        show(LinkState.Lost(obdLink, ScanProblem.CouldNotConnect))
        compose.onNodeWithText("Disconnect").assertDoesNotExist()
    }

    @Test
    fun aHeldLinkWithNotificationsOffSaysItKeepsGoingUnseen() {
        show(LinkState.Connected(obdLink), notificationsOff = true)
        compose.onNodeWithText("Notifications are off", substring = true).assertExists()
    }

    @Test
    fun aLostLinkNeedsNoNotificationNotice() {
        show(LinkState.Lost(obdLink, ScanProblem.CouldNotConnect), notificationsOff = true)
        compose.onNodeWithText("Notifications are off", substring = true).assertDoesNotExist()
    }

    @Test
    fun noAdapterPickedShowsNoLinkLine() {
        show()
        compose.onNodeWithText("Connected", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Connecting", substring = true).assertDoesNotExist()
    }
}
