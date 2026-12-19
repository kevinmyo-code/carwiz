package app.otto.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.MaintenanceLog
import app.otto.garage.ServiceInterval
import app.otto.garage.ServiceIntervals
import app.otto.model.Miles
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1100dp-xhdpi")
class ServiceIntervalsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved = mutableListOf<Map<ServiceItem, ServiceInterval>>()
    private val oilByMiles = checkNotNull(ServiceInterval.of(Miles(10_000), null))

    private fun show() = compose.setContent {
        OttoTheme {
            ServiceIntervalsScreen(car("GTI").copy(maintenance = MaintenanceLog().withIntervals(mapOf(ServiceItem.OilChange to oilByMiles))), Units.UsCustomary, onSave = { saved += it }, onBack = {})
        }
    }

    private fun field(label: String, at: Int) = compose.onAllNodes(hasSetTextAction() and hasText(label))[at]

    @Test
    fun eachItemStartsFromTheCarsIntervals() {
        show()
        compose.onNodeWithText("Service intervals").assertExists()
        compose.onNodeWithText("An item comes due at the distance or the time, whichever comes first.", substring = true).assertExists()
        field("Every", 0).assert(hasText("10000"))
        field("Every", 2).assert(hasText("25000"))
        field("Or every", 2).assert(hasText("24"))
    }

    @Test
    fun savingHandsBackTheTypedIntervals() {
        show()
        field("Or every", 0).performTextReplacement("12")
        field("Every", 1).performTextReplacement("")
        compose.onNodeWithText("Save intervals").performClick()
        val expected = mapOf(
            ServiceItem.OilChange to ServiceInterval.of(Miles(10_000), 12),
            ServiceItem.TireRotation to ServiceInterval.of(null, 6),
            ServiceItem.BrakePads to ServiceIntervals.of(ServiceItem.BrakePads),
        )
        assertEquals(listOf(expected), saved)
    }

    @Test
    fun anItemWithBothFieldsEmptyCannotBeSaved() {
        show()
        field("Every", 1).performTextReplacement("")
        field("Or every", 1).performTextReplacement("")
        compose.onNodeWithText("Fill in miles, months, or both.").assertExists()
        compose.onNodeWithText("Save intervals").assertIsNotEnabled()
        field("Or every", 1).performTextReplacement("3")
        compose.onNodeWithText("Save intervals").assertIsEnabled()
    }

    @Test
    fun aValueOutOfRangeSaysWhatToType() {
        show()
        field("Every", 0).performTextReplacement("50")
        field("Or every", 0).performTextReplacement("200")
        compose.onNodeWithText("Type a distance from 100 mi to 100,000 mi. Type 1 to 120 months.").assertExists()
        compose.onNodeWithText("Save intervals").assertIsNotEnabled()
    }
}
