package app.otto.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.otto.model.Vin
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

    private val saved = mutableListOf<Pair<String, Vin?>>()

    private fun show() = compose.setContent {
        OttoTheme { AddCarScreen(onSave = { name, vin -> saved += name to vin }, onBack = {}) }
    }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label))

    @Test
    fun carIsSavedByNameWithoutAVin() {
        show()
        compose.onNodeWithText("Save to garage").assertIsNotEnabled()
        field("Name").performTextInput("Weekend truck")
        compose.onNodeWithText("Save to garage").performClick()
        assertEquals(listOf<Pair<String, Vin?>>("Weekend truck" to null), saved)
    }

    @Test
    fun typedVinIsCheckedBeforeSaving() {
        show()
        field("Name").performTextInput("Corolla")
        field("VIN").performTextInput("2T1BURHE0JC00000O")
        compose.onNodeWithText("A VIN has 17 letters and digits, with no I, O or Q.").assertExists()
        compose.onNodeWithText("Save to garage").assertIsNotEnabled()
    }

    @Test
    fun typedVinIsSavedWithTheCar() {
        show()
        field("Name").performTextInput("Corolla")
        field("VIN").performTextInput("2t1burhe0jc000001")
        compose.onNodeWithText("Save to garage").assertIsEnabled().performClick()
        assertEquals(listOf<Pair<String, Vin?>>("Corolla" to corollaVin), saved)
    }
}
