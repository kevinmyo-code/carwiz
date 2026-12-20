package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.AdapterLamp
import app.otto.garage.SavedCar
import app.otto.model.Units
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
    private val daily = car("Daily driver", reads())
    private val truck = car("Weekend truck")
    private val corolla = car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)).drivenTo(84_210)

    private fun show(car: HomeCar, cars: List<SavedCar> = listOf(daily, truck), callLive: Boolean = false, dark: Boolean = false) = compose.setContent {
        OttoTheme(dark) {
            HomeScreen(
                cars = cars,
                car = car,
                units = Units.UsCustomary,
                callLive = callLive,
                look = HomeLook(dark) { taps += "look" },
                picks = CarPicks(onPick = { taps += "pick ${it.value}" }, onAnotherCar = { taps += "another" }, onGarage = { taps += "garage" }),
                adapter = AdapterLamp.NoAdapter,
                onAdapter = { taps += "adapter" },
                onCall = { taps += "call" },
                onSettings = { taps += "settings" },
                onOpenCar = { taps += "car ${it.value}" },
                onShown = {},
            )
        }
    }

    private fun openPicker(name: String) = compose.onNodeWithContentDescription("Car: $name. Choose a car").performClick()

    @Test
    fun theCallBlockCallsOttoAboutTheSelectedCar() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("About Daily driver").assertExists()
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheCallBlockReturnsToIt() {
        show(HomeCar.Own(daily), callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun homeLeavesPastCallsToSettings() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Past calls").assertDoesNotExist()
    }

    @Test
    fun aCarInTroubleShowsItsHealthItsLastScanAndItsStats() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithText("Engine light on").assertExists()
        compose.onNodeWithText("2 active codes. Scanned", substring = true).assertExists()
        compose.onNodeWithText("Codes").assertExists()
        compose.onNodeWithText("2").assertExists()
        compose.onNodeWithText("Monitors").assertExists()
        compose.onNodeWithText("1 of 2").assertExists()
        compose.onNodeWithText("Odometer, mi").assertExists()
        compose.onNodeWithText("84,210").assertExists()
    }

    @Test
    fun theStatusBlockOpensTheCar() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithContentDescription("Open Mum's Corolla").performClick()
        assertEquals(listOf("car Mum's Corolla"), taps)
    }

    @Test
    fun aClearCarSaysSoAndCountsNoCodes() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("All clear").assertExists()
        compose.onNodeWithText("No codes. Scanned", substring = true).assertExists()
        compose.onNodeWithText("0").assertExists()
        compose.onNodeWithText("Odometer", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCarNeverScannedSaysSoAndShowsNoStats() {
        show(HomeCar.Own(truck.drivenTo(12_000)))
        compose.onNodeWithText("Not scanned yet").assertExists()
        compose.onNodeWithText("Codes").assertDoesNotExist()
        compose.onNodeWithText("Odometer", substring = true).assertDoesNotExist()
    }

    @Test
    fun theTopCodeTileShowsTheFirstCodeAndItsMeaningAndOpensTheCar() {
        show(HomeCar.Own(corolla))
        compose.onNodeWithText("Top code").assertExists()
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("Catalyst System Efficiency Below Threshold Bank 1").performClick()
        assertEquals(listOf("car Mum's Corolla"), taps)
    }

    @Test
    fun aCarWithNoCodesHasNoTopCodeTile() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Top code").assertDoesNotExist()
    }

    @Test
    fun theMissingDetailsMarkerNamesTheGapsAndOpensTheCar() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Missing").assertExists()
        compose.onNodeWithText("Make", substring = true).performClick()
        assertEquals(listOf("car Daily driver"), taps)
    }

    @Test
    fun withAnotherCarPickedHomeSaysItIsNotInTheGarage() {
        show(HomeCar.Another)
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").assertExists()
        compose.onNodeWithText("About another car").assertExists()
        compose.onNodeWithText("All clear").assertDoesNotExist()
        compose.onNodeWithText("Not scanned yet").assertDoesNotExist()
        compose.onNodeWithText("Codes").assertDoesNotExist()
    }

    @Test
    fun theAnotherCarBlockOpensTheGarage() {
        show(HomeCar.Another)
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun withNoCarHomePointsToTheGarageAndTheCallNamesNoCar() {
        show(HomeCar.None, cars = emptyList())
        compose.onNodeWithText("About", substring = true).assertDoesNotExist()
        compose.onNodeWithText("No car yet").performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun thePickerListsEachCarAndPicksOne() {
        show(HomeCar.Own(daily))
        openPicker("Daily driver")
        compose.onNode(hasText("Daily driver") and isSelected()).assertExists()
        compose.onNodeWithText("Weekend truck").performClick()
        assertEquals(listOf("pick Weekend truck"), taps)
    }

    @Test
    fun thePickerOffersAnotherCarAndTheGarage() {
        show(HomeCar.Own(daily))
        openPicker("Daily driver")
        compose.onNodeWithText("Another car").performClick()
        openPicker("Daily driver")
        compose.onNodeWithText("My garage").performClick()
        assertEquals(listOf("another", "garage"), taps)
    }

    @Test
    fun duringACallThePickerCannotSwitchCars() {
        show(HomeCar.Own(daily), callLive = true)
        openPicker("Daily driver")
        compose.onNodeWithText("Weekend truck").assertIsNotEnabled()
        compose.onNodeWithText("Another car").assertIsNotEnabled()
    }

    @Test
    fun theGearOpensSettings() {
        show(HomeCar.None)
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("settings"), taps)
    }

    @Test
    fun theAdapterKeySaysWhetherTheAdapterIsConnectedAndOpensTheAdapterScreen() {
        val words = mapOf(
            AdapterLamp.NoAdapter to "No adapter",
            AdapterLamp.Waiting to "Adapter connecting",
            AdapterLamp.Connected to "Adapter connected",
            AdapterLamp.Stopped to "Adapter not connected",
        )
        var shown by mutableStateOf(AdapterLamp.NoAdapter)
        compose.setContent {
            OttoTheme {
                HomeScreen(listOf(daily), HomeCar.Own(daily), Units.UsCustomary, callLive = false, HomeLook(false) {}, CarPicks({}, {}, {}), shown, onAdapter = { taps += "adapter" }, onCall = {}, onSettings = {}, onOpenCar = {}, onShown = {})
            }
        }
        words.forEach { (lamp, word) ->
            shown = lamp
            compose.onNodeWithContentDescription(word).performClick()
        }
        assertEquals(List(words.size) { "adapter" }, taps)
    }

    @Test
    fun inLightTheToggleOffersDarkMode() {
        show(HomeCar.None, dark = false)
        compose.onNodeWithContentDescription("Dark mode").performClick()
        assertEquals(listOf("look"), taps)
    }

    @Test
    fun inDarkTheToggleOffersLightMode() {
        show(HomeCar.None, dark = true)
        compose.onNodeWithContentDescription("Light mode").performClick()
        assertEquals(listOf("look"), taps)
    }
}
