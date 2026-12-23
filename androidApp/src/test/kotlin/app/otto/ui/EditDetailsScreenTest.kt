package app.otto.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.CarForm
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.detailsForm
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EditDetailsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val saves = mutableListOf<Pair<CarForm, CarForm>>()
    private val known = truck.reading(Miles(63_000))

    private fun SavedCar.reading(miles: Miles, daysAgo: Int = 1) =
        copy(odometers = OdometerReadings.of(OdometerReading(miles, Clock.System.now() - daysAgo.days, OdometerSource.Told)))

    private fun show(car: SavedCar) = compose.setContent { OttoTheme { EditDetailsScreen(car, Units.UsCustomary, onSave = { start, form -> saves += start to form }, onBack = {}) } }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label))

    @Test
    fun aCarWithGapsCountsThemAndAsksForThem() {
        show(car("GTI"))
        compose.onNodeWithText("Car details").assertExists()
        compose.onNodeWithText("GTI").assertExists()
        compose.onNodeWithText("6 details missing").assertExists()
        compose.onNodeWithText("Otto still needs").assertExists()
        compose.onNodeWithText("Leave any empty").assertExists()
    }

    @Test
    fun oneGapIsCountedAsOne() {
        show(truck)
        compose.onNodeWithText("1 detail missing").assertExists()
    }

    @Test
    fun aCarWithEverythingKnownShowsWhatWasTold() {
        show(known)
        compose.onNodeWithText("All details known").assertExists()
        compose.onNodeWithText("What you told Otto").assertExists()
        field("Make").assert(hasText("Ford"))
        field("Engine").assert(hasText("3.5"))
    }

    @Test
    fun aFreshOdometerIsNotAskedFor() {
        show(known)
        field("Odometer").assertDoesNotExist()
    }

    @Test
    fun anOdometerReadLongAgoIsAskedForAgain() {
        show(truck.reading(Miles(63_000), daysAgo = 90))
        field("Odometer").performScrollTo().assertExists()
    }

    @Test
    fun aCarThatReportsNoOdometerSaysSoUnderTheField() {
        show(truck.copy(scans = listOf(Scan(Clock.System.now(), reads()))))
        compose.onNodeWithText("This car does not report its odometer.").performScrollTo().assertExists()
    }

    @Test
    fun savingHandsBackTheFormAsItOpenedAndAsItIs() {
        show(known)
        field("Make").performScrollTo().performTextReplacement("Lincoln")
        compose.onNodeWithText("Save").performClick()
        val start = known.detailsForm()
        assertEquals(listOf(start to start.copy(make = "Lincoln")), saves)
    }

    @Test
    fun aYearThatIsNotAYearCannotBeSaved() {
        show(known)
        field("Year").performScrollTo().performTextReplacement("17")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        field("Year").performTextReplacement("2018")
        compose.onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun aFuelTheChoicesDoNotListIsNamedAndKept() {
        show(known.copy(told = known.told.copy(fuel = Fuel.PlugInHybrid)))
        compose.onNodeWithText("Plug-in hybrid").performScrollTo().assertExists()
        compose.onNodeWithText("Save").performClick()
        assertEquals(Fuel.PlugInHybrid, saves.single().second.fuel)
    }

    @Test
    fun whatWasTypedSurvivesTheScreenBeingRebuilt() {
        val restoring = StateRestorationTester(compose)
        restoring.setContent { OttoTheme { EditDetailsScreen(known, Units.UsCustomary, onSave = { start, form -> saves += start to form }, onBack = {}) } }
        field("Make").performScrollTo().performTextReplacement("Lincoln")
        restoring.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Save").performClick()
        assertEquals("Ford" to "Lincoln", saves.single().let { (start, form) -> start.make to form.make })
    }
}
