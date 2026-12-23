package app.otto.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.otto.garage.CarForm
import app.otto.model.Fuel
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AddCarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val added = mutableListOf<CarForm>()
    private val empty = CarForm(name = "", vin = "", make = "", model = "", year = "", engine = "", fuel = null, odometer = "")

    private var notMine = 0

    private fun show(units: Units = Units.UsCustomary, onNotMine: (() -> Unit)? = { notMine++ }) = compose.setContent {
        OttoTheme { AddCarScreen(units, ScanState.Idle, noScan, onAdd = { added += it }, onNotMine = onNotMine, onBack = {}) }
    }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label)).performScrollTo()

    private fun addCar() = compose.onNode(hasText("Add car") and hasClickAction())

    @Test
    fun aCarCanBeAddedWithEveryFieldEmpty() {
        show()
        compose.onAllNodesWithText("Add car").assertCountEquals(2)
        compose.onNodeWithText("Missing details").assertExists()
        compose.onNodeWithText("All optional").assertExists()
        addCar().assertIsEnabled().performClick()
        assertEquals(listOf(empty), added)
    }

    @Test
    fun aDoubleTapAddsTheCarOnce() {
        show()
        addCar().performClick()
        addCar().performClick()
        assertEquals(listOf(empty), added)
        addCar().assertIsNotEnabled()
    }

    @Test
    fun aVinAlreadyInTheGarageSaysSoAndKeepsAddCarOff() {
        compose.setContent { OttoTheme { AddCarScreen(Units.UsCustomary, ScanState.Idle, noScan, onAdd = { added += it }, onNotMine = null, onBack = {}, vinInGarage = { it.vin == "2T1BURHE0JC000001" }) } }
        field("VIN (optional)").performTextInput("2T1BURHE0JC000001")
        compose.onNodeWithText("Already in your garage.").assertExists()
        addCar().assertIsNotEnabled()
    }

    @Test
    fun everyDetailTypedIsAddedWithTheCar() {
        show()
        field("VIN (optional)").performTextInput("2t1burhe0jc000001")
        field("Make").performTextInput("Toyota")
        field("Model").performTextInput("Corolla")
        field("Year").performTextInput("2018")
        field("Engine").performTextInput("1.8")
        compose.onNodeWithText("Gasoline").performScrollTo().performClick()
        field("Odometer").performTextInput("84210")
        field("Name (optional)").performTextInput("Mum's car")
        addCar().performClick()
        assertEquals(listOf(CarForm("Mum's car", "2t1burhe0jc000001", "Toyota", "Corolla", "2018", "1.8", Fuel.Gasoline, "84210")), added)
    }

    @Test
    fun aWrongVinSaysWhyAndKeepsAddCarOff() {
        show()
        field("VIN (optional)").performTextInput("2T1BURHE0JC00000O")
        compose.onNodeWithText("17 letters and digits. No I, O, or Q.").assertExists()
        addCar().assertIsNotEnabled()
    }

    @Test
    fun aWrongYearEngineOrOdometerSaysWhatToType() {
        show()
        field("Year").performTextInput("19")
        field("Engine").performTextInput("25")
        field("Odometer").performTextInput("lots")
        compose.onNodeWithText("Enter a year, such as 2016.").assertExists()
        compose.onNodeWithText("Enter liters, such as 2.5.").assertExists()
        compose.onNodeWithText("Enter a whole number.").assertExists()
        addCar().assertIsNotEnabled()
    }

    @Test
    fun aSecondTapOnTheFuelTypeClearsIt() {
        show()
        val diesel = compose.onNodeWithText("Diesel").performScrollTo()
        diesel.performClick().assertIsSelected()
        diesel.performClick().assertIsNotSelected()
        addCar().performClick()
        assertEquals(listOf(empty), added)
    }

    @Test
    fun theOdometerTakesTheAppsUnits() {
        show(Units.Metric)
        field("Odometer")
        compose.onNodeWithText("km").assertExists()
    }

    @Test
    fun aNameStopsAtTwentyFourCharacters() {
        show()
        field("Name (optional)").performTextInput("The very long name of a family car")
        addCar().performClick()
        assertEquals("The very long name of a ", added.single().name)
    }

    @Test
    fun aPhoneWithACameraCanScanTheVinIntoTheForm() {
        thisPhoneHasACamera()
        show()
        compose.onNodeWithText("Scan VIN").performScrollTo().assertIsEnabled()
    }

    @Test
    fun aCarThatIsNotMineCanBePickedInstead() {
        show()
        compose.onNodeWithText("Other car").performScrollTo().performClick()
        assertEquals(1, notMine)
    }

    @Test
    fun duringACallACarThatIsNotMineIsNotOffered() {
        show(onNotMine = null)
        compose.onNodeWithText("Other car").assertDoesNotExist()
    }
}
