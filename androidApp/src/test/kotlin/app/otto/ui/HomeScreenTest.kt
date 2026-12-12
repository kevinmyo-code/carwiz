package app.otto.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show(car: SavedCar?, link: LinkState = LinkState.Idle, callLive: Boolean = false) = compose.setContent {
        OttoTheme {
            HomeScreen(
                car = car,
                link = link,
                callLive = callLive,
                onCall = { taps += "call" },
                onGarage = { taps += "garage" },
                onSettings = { taps += "settings" },
                onOpenCar = { taps += "car ${it.value}" },
            )
        }
    }

    @Test
    fun theCallKeyCallsOtto() {
        show(car("Daily driver", reads()))
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheKeyReturnsToIt() {
        show(car("Daily driver", reads()), callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun theSelectedCarShowsItsHealthWord() {
        show(car("Mum's Corolla", reads(stored = codes("P0420"), engineLight = true)))
        compose.onNodeWithText("ENGINE LIGHT ON").assertExists()
        compose.onNodeWithText("1 active code. Scanned", substring = true).assertExists()
    }

    @Test
    fun aCarNeverScannedSaysSo() {
        show(car("Weekend truck"))
        compose.onNodeWithText("NOT SCANNED YET").assertExists()
    }

    @Test
    fun theCarRowOpensTheCar() {
        show(car("Daily driver", reads()))
        compose.onNodeWithContentDescription("Open Daily driver").performClick()
        assertEquals(listOf("car Daily driver"), taps)
    }

    @Test
    fun theSwitcherNamesTheCarAndOpensTheGarage() {
        show(car("Daily driver", reads()))
        compose.onNodeWithText("ALL CLEAR").assertExists()
        compose.onAllNodesWithText("Daily driver")[0].performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun withNoCarHomePointsToTheGarage() {
        show(car = null)
        compose.onNodeWithText("No car yet").performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun theSettingsIconOpensSettings() {
        show(car = null)
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("settings"), taps)
    }

    @Test
    fun theLinkLineNamesTheAdapter() {
        show(car = null, link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")))
        compose.onNodeWithText("Connected to OBDLink CX").assertExists()
    }
}
