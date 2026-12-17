package app.otto.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
    private val daily = car("Daily driver", reads())
    private val truck = car("Weekend truck")

    private fun show(car: HomeCar, cars: List<SavedCar> = listOf(daily, truck), callLive: Boolean = false, dark: Boolean = false) = compose.setContent {
        OttoTheme(dark) {
            HomeScreen(
                cars = cars,
                car = car,
                callLive = callLive,
                look = HomeLook(dark) { taps += "look" },
                picks = CarPicks(onPick = { taps += "pick ${it.value}" }, onAnotherCar = { taps += "another" }, onGarage = { taps += "garage" }),
                onCall = { taps += "call" },
                onSettings = { taps += "settings" },
                onOpenCar = { taps += "car ${it.value}" },
                onShown = {},
            )
        }
    }

    private fun openPicker(name: String) = compose.onNodeWithContentDescription("Car: $name. Choose a car").performClick()

    @Test
    fun theCallKeyCallsOtto() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun duringACallTheKeyReturnsToIt() {
        show(HomeCar.Own(daily), callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun homeShowsOnlyThePickerTheCallKeyAndTheCar() {
        show(HomeCar.Own(daily))
        compose.onNodeWithText("Past calls").assertDoesNotExist()
        compose.onNodeWithText("Another car").assertDoesNotExist()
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
    fun withAnotherCarPickedHomeShowsItInPlaceOfTheCarWithNoHealthWord() {
        show(HomeCar.Another)
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").assertExists()
        compose.onNodeWithText("ALL CLEAR").assertDoesNotExist()
        compose.onNodeWithText("NOT SCANNED YET").assertDoesNotExist()
    }

    @Test
    fun theAnotherCarCardOpensTheGarage() {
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
        show(HomeCar.Own(truck))
        compose.onNodeWithText("NOT SCANNED YET").assertExists()
    }

    @Test
    fun theCarCardOpensTheCar() {
        show(HomeCar.Own(daily))
        compose.onNodeWithContentDescription("Open Daily driver").performClick()
        assertEquals(listOf("car Daily driver"), taps)
    }

    @Test
    fun withNoCarHomePointsToTheGarage() {
        show(HomeCar.None, cars = emptyList())
        compose.onNodeWithText("No car yet").performClick()
        assertEquals(listOf("garage"), taps)
    }

    @Test
    fun theGearOpensSettings() {
        show(HomeCar.None)
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("settings"), taps)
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
