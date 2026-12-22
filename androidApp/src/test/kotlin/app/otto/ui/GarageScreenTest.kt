package app.otto.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.garage.SelectedCar
import app.otto.garage.VinDecode
import app.otto.garage.heldAdapter
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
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
class GarageScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val corolla = CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline)
    private val garage = Garage(
        cars = listOf(
            car("Daily driver", reads()).copy(
                decode = VinDecode.Decoded(corolla, warnings = emptySet()),
                odometers = OdometerReadings.of(OdometerReading(Miles(64_000), Clock.System.now() - 2.days, OdometerSource.Told)),
            ),
            car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true))
                .copy(vin = corollaVin, decode = VinDecode.Decoded(corolla.copy(engine = null), warnings = emptySet())),
            car("Weekend truck"),
        ),
        selected = SelectedCar.Own(CarId("Daily driver")),
    )
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val opened = mutableListOf<CarId>()
    private val edited = mutableListOf<CarId>()
    private val selected = mutableListOf<CarId>()
    private val deleted = mutableListOf<CarId>()
    private var shared = 0
    private var pickedAnother = 0
    private var disconnected = 0
    private var adapterOpened = 0

    private fun show(link: LinkState = LinkState.Idle, notificationsOff: Boolean = false, held: NearbyAdapter? = link.heldAdapter, garage: Garage = this.garage, callLive: Boolean = false, synced: Boolean = false) = compose.setContent {
        OttoTheme {
            GarageScreen(
                garage = garage,
                photos = emptyMap(),
                link = link,
                held = held,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                callLive = callLive,
                synced = synced,
                onSelect = { selected += it },
                onOpen = { opened += it },
                onEditDetails = { edited += it },
                onAnotherCar = { pickedAnother++ },
                onDelete = { deleted += it },
                onAdd = {},
                onShareLog = { shared++ },
                onDisconnect = { disconnected++ },
                onOpenAdapter = { adapterOpened++ },
                onBack = {},
                notificationsOff = notificationsOff,
            )
        }
    }

    private fun scrollTo(node: SemanticsMatcher) {
        compose.onNode(hasScrollAction()).performScrollToNode(node)
    }

    private fun showLink(link: LinkState, notificationsOff: Boolean = false, held: NearbyAdapter? = link.heldAdapter) {
        show(link, notificationsOff, held)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Scan"))
    }

    @Test
    fun eachCarShowsItsHealthWord() {
        show()
        compose.onNodeWithText("All clear").assertExists()
        compose.onNodeWithText("Engine light on").assertExists()
        scrollTo(hasText("Not scanned yet"))
        compose.onNodeWithText("Not scanned yet").assertExists()
    }

    @Test
    fun onlyTheSelectedCarCarriesTheSelectedTag() {
        show()
        compose.onAllNodesWithText("Selected").assertCountEquals(1)
        compose.onNodeWithContentDescription("Open Daily driver").assert(hasText("Selected"))
    }

    @Test
    fun anotherCarIsListedAfterTheGarageCarsAndPicksAnotherCar() {
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Another car"))
        val lastCar = compose.onNodeWithContentDescription("Open Weekend truck").getUnclippedBoundsInRoot()
        val another = compose.onNodeWithText("Another car").getUnclippedBoundsInRoot()
        assertTrue(another.top >= lastCar.bottom)
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").assertExists()
        compose.onNodeWithText("Another car").performClick()
        assertEquals(1, pickedAnother)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun withAnotherCarPickedOnlyAnotherCarCarriesTheSelectedTag() {
        show(garage = garage.selectAnotherCar())
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Another car"))
        compose.onAllNodesWithText("Selected").assertCountEquals(1)
        compose.onNodeWithText("Another car").assert(hasText("Selected"))
    }

    @Test
    fun aCarShowsItsVin() {
        show()
        compose.onNodeWithText(corollaVin.value).assertExists()
    }

    @Test
    fun aCarMissingDetailsSaysWhichOnes() {
        show()
        compose.onNodeWithText("Engine, odometer").assertExists()
        scrollTo(hasText("Make, model, year, engine, fuel type, odometer"))
        compose.onNodeWithText("Make, model, year, engine, fuel type, odometer").assertExists()
        compose.onAllNodesWithText("Missing").assertCountEquals(2)
    }

    @Test
    fun tappingTheMissingDetailsMarkerOpensItsCarsDetails() {
        show()
        compose.onNodeWithText("Engine, odometer").performClick()
        assertEquals(listOf(CarId("Mum's Corolla")), edited)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun tappingACarSelectsAndOpensIt() {
        show()
        compose.onNodeWithContentDescription("Open Mum's Corolla").performClick()
        assertEquals(listOf(CarId("Mum's Corolla")), selected)
        assertEquals(listOf(CarId("Mum's Corolla")), opened)
    }

    @Test
    fun duringACallTappingACarOpensItButKeepsTheSelection() {
        show(callLive = true)
        compose.onNodeWithContentDescription("Open Mum's Corolla").performClick()
        assertEquals(emptyList(), selected)
        assertEquals(listOf(CarId("Mum's Corolla")), opened)
    }

    @Test
    fun duringACallAnotherCarAndAddCarAreOffAndTheGarageSaysWhy() {
        show(callLive = true)
        compose.onNodeWithText("You can change the selected car or delete a car after the call.").assertExists()
        compose.onNodeWithText("Add car").assertIsNotEnabled()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Another car"))
        compose.onNodeWithText("Another car").assertIsNotEnabled().performClick()
        assertEquals(0, pickedAnother)
    }

    @Test
    fun duringACallNoCarCanBeDeleted() {
        show(callLive = true)
        compose.onNodeWithContentDescription("Delete Weekend truck").assertDoesNotExist()
        compose.onNodeWithContentDescription("Delete Mum's Corolla").assertDoesNotExist()
    }

    @Test
    fun deletingACarAsksFirst() {
        show()
        scrollTo(hasContentDescription("Delete Weekend truck"))
        compose.onNodeWithContentDescription("Delete Weekend truck").performClick()
        assertEquals(emptyList(), deleted)
        compose.onNodeWithText("Delete Weekend truck?").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf(CarId("Weekend truck")), deleted)
    }

    private fun askToDeleteTheTruck() {
        scrollTo(hasContentDescription("Delete Weekend truck"))
        compose.onNodeWithContentDescription("Delete Weekend truck").performClick()
        compose.onNodeWithText("Delete Weekend truck?").assertExists()
    }

    @Test
    fun deletingACarWhileSignedInSaysThatItGoesOnAllPhones() {
        show(synced = true)
        askToDeleteTheTruck()
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertExists()
    }

    @Test
    fun deletingACarWhileSignedOutSaysNothingOfOtherPhones() {
        show(synced = false)
        askToDeleteTheTruck()
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertDoesNotExist()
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
        showLink(LinkState.Connected(obdLink))
        compose.onNodeWithText("Adapter").assertExists()
        compose.onNodeWithText("Connected to OBDLink CX").assertExists()
    }

    @Test
    fun aReconnectingLinkSaysItWaitsForTheAdapter() {
        showLink(LinkState.Reconnecting(obdLink, attempt = 3))
        compose.onNodeWithText("Waiting for OBDLink CX. Otto connects when it is in range.").assertExists()
        compose.onNodeWithText("Connected", substring = true).assertDoesNotExist()
    }

    @Test
    fun aLostLinkSaysWhy() {
        showLink(LinkState.Lost(NearbyAdapter("00:22", null), ScanProblem.NotAnAdapter))
        compose.onNodeWithText("Not connected to 00:22").assertExists()
        compose.onNodeWithText("That device is not an OBD adapter.").assertExists()
    }

    @Test
    fun aHeldLinkCanBeDisconnected() {
        showLink(LinkState.Reconnecting(obdLink, attempt = 1))
        compose.onNodeWithText("Disconnect").performClick()
        assertEquals(1, disconnected)
    }

    @Test
    fun theAdapterBlockOpensTheAdapterScreen() {
        showLink(LinkState.Connected(obdLink))
        compose.onNodeWithText("Change adapter").performClick()
        assertEquals(1, adapterOpened)
    }

    @Test
    fun anAsleepLinkSaysOttoStoppedLookingAndCanStillBeDisconnected() {
        showLink(LinkState.Asleep(obdLink))
        compose.onNodeWithText("Otto stopped looking for OBDLink CX to save battery. It looks again when you open the app, call, or scan.").assertExists()
        compose.onNodeWithText("Disconnect").performClick()
        assertEquals(1, disconnected)
    }

    @Test
    fun anAsleepLinkNeedsNoNotificationNotice() {
        showLink(LinkState.Asleep(obdLink), notificationsOff = true)
        compose.onNodeWithText("Notifications are off", substring = true).assertDoesNotExist()
    }

    @Test
    fun aLostLinkHasNothingToDisconnect() {
        showLink(LinkState.Lost(obdLink, ScanProblem.CouldNotConnect))
        compose.onNodeWithText("Disconnect").assertDoesNotExist()
    }

    @Test
    fun aLostLinkThatIsStillSavedCanBeDisconnected() {
        showLink(LinkState.Lost(obdLink, ScanProblem.NotAllowed), held = obdLink)
        compose.onNodeWithText("Disconnect").performClick()
        assertEquals(1, disconnected)
    }

    @Test
    fun aHeldLinkWithNotificationsOffSaysItKeepsGoingUnseen() {
        showLink(LinkState.Connected(obdLink), notificationsOff = true)
        compose.onNodeWithText("Notifications are off", substring = true).assertExists()
    }

    @Test
    fun aLostLinkNeedsNoNotificationNotice() {
        showLink(LinkState.Lost(obdLink, ScanProblem.CouldNotConnect), notificationsOff = true)
        compose.onNodeWithText("Notifications are off", substring = true).assertDoesNotExist()
    }

    @Test
    fun noAdapterPickedShowsNoLinkLine() {
        showLink(LinkState.Idle)
        compose.onNodeWithText("Adapter").assertDoesNotExist()
        compose.onNodeWithText("Connected", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Connecting", substring = true).assertDoesNotExist()
    }
}
