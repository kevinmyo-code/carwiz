package app.otto.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.theme.OttoTheme
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()
    private val noCalls = PastCalls.Kept(emptyList())

    private fun show(car: HomeCar, link: LinkState = LinkState.Idle, callLive: Boolean = false, pastCalls: PastCalls = noCalls) = compose.setContent {
        OttoTheme {
            HomeScreen(
                car = car,
                link = link,
                callLive = callLive,
                onCall = { taps += "call" },
                onGarage = { taps += "garage" },
                onSettings = { taps += "settings" },
                onOpenCar = { taps += "car ${it.value}" },
                pastCalls = pastCalls,
                onPastCalls = { taps += "past calls" },
                onShown = {},
            )
        }
    }

    @Test
    fun theCallKeyCallsOtto() {
        show(HomeCar.Own(car("Daily driver", reads())))
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheKeyReturnsToIt() {
        show(HomeCar.Own(car("Daily driver", reads())), callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun homeHasNoAnotherCarButtonBecauseAnotherCarIsPickedInTheGarage() {
        show(HomeCar.Own(car("Daily driver", reads())))
        compose.onNodeWithText("Another car").assertDoesNotExist()
    }

    @Test
    fun withAnotherCarPickedHomeShowsItInPlaceOfTheCarRowWithNoHealthWord() {
        show(HomeCar.Another)
        compose.onAllNodesWithText("Another car").assertCountEquals(2)
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").assertExists()
        compose.onNodeWithText("ALL CLEAR").assertDoesNotExist()
        compose.onNodeWithText("NOT SCANNED YET").assertDoesNotExist()
        compose.onNodeWithText("No car yet").assertDoesNotExist()
    }

    @Test
    fun theAnotherCarRowOpensTheGarageToPickACar() {
        show(HomeCar.Another)
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun theSelectedCarShowsItsHealthWord() {
        show(HomeCar.Own(car("Mum's Corolla", reads(stored = codes("P0420"), engineLight = true))))
        compose.onNodeWithText("ENGINE LIGHT ON").assertExists()
        compose.onNodeWithText("1 active code. Scanned", substring = true).assertExists()
    }

    @Test
    fun aCarNeverScannedSaysSo() {
        show(HomeCar.Own(car("Weekend truck")))
        compose.onNodeWithText("NOT SCANNED YET").assertExists()
    }

    @Test
    fun theCarRowOpensTheCar() {
        show(HomeCar.Own(car("Daily driver", reads())))
        compose.onNodeWithContentDescription("Open Daily driver").performClick()
        assertEquals(listOf("car Daily driver"), taps)
    }

    @Test
    fun theSwitcherNamesTheCarAndOpensTheGarage() {
        show(HomeCar.Own(car("Daily driver", reads())))
        compose.onNodeWithText("ALL CLEAR").assertExists()
        compose.onAllNodesWithText("Daily driver")[0].performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun withNoCarHomePointsToTheGarage() {
        show(HomeCar.None)
        compose.onNodeWithText("No car yet").performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun theSettingsIconOpensSettings() {
        show(HomeCar.None)
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("settings"), taps)
    }

    @Test
    fun theLinkLineNamesTheAdapter() {
        show(HomeCar.None, link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")))
        compose.onNodeWithText("Connected to OBDLink CX").assertExists()
    }

    @Test
    fun thePastCallsRowShowsTheLastCallAndOpensPastCalls() {
        show(HomeCar.None, pastCalls = PastCalls.Kept(listOf(pastCall(car = "GTI", length = 84.seconds), pastCall(car = "Mum's Corolla"))))
        compose.onNodeWithText("GTI · 1 min", substring = true).assertExists()
        compose.onNodeWithText("Mum's Corolla", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Past calls").performScrollTo().performClick()
        assertEquals(listOf("past calls"), taps)
    }

    @Test
    fun withNoCallsThePastCallsRowSaysSo() {
        show(HomeCar.None)
        compose.onNodeWithText("No calls yet.").assertExists()
    }

    @Test
    fun anUnreadableHistoryIsNotShownAsNoCalls() {
        show(HomeCar.None, pastCalls = PastCalls.Unreadable)
        compose.onNodeWithText("Otto could not read your past calls.").assertExists()
        compose.onNodeWithText("No calls yet.").assertDoesNotExist()
    }
}
