package app.otto.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.Garage
import app.otto.garage.readTypedVin
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VinSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val jeep = CarId("jeep")
    private val garage = Garage().add(CarId("sedan"), "Sedan", corollaVin).add(jeep, "Old Jeep")
    private val events = mutableListOf<String>()

    private fun show(current: Vin? = null) = compose.setContent {
        OttoTheme {
            VinSheet(current, VinActions(read = { garage.readTypedVin(jeep, it) }, onType = { events += it }), onDismiss = { events += "closed" })
        }
    }

    private fun type(text: String) = compose.onNode(hasSetTextAction()).performTextReplacement(text)

    @Test
    fun aVinIsSavedAndTheSheetCloses() {
        show()
        compose.onNodeWithText("17 characters", substring = true).assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        type("19xfc2f59ge000002")
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals(listOf("19xfc2f59ge000002", "closed"), events)
    }

    @Test
    fun aTextThatIsNotAVinSaysWhyAndCannotBeSaved() {
        show()
        type("19XFC2F59GE00000O")
        compose.onNodeWithText("A VIN has 17 letters and digits, with no I, O or Q.").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun aVinOfAnotherCarSaysSoAndCannotBeSaved() {
        show()
        type("2t1burhe0jc000001")
        compose.onNodeWithText("This VIN is already in your garage.").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun aTypedVinOpensReadyToCorrect() {
        show(Vin.parse("19XFC2F59GE000002"))
        compose.onNodeWithText("Change the VIN").assertExists()
        compose.onNode(hasSetTextAction() and hasText("19XFC2F59GE000002")).assertExists()
    }

    @Test
    fun aVinFromTheCameraIsCheckedAndSavedLikeATypedOne() {
        thisPhoneHasACamera()
        val reader = HeldReader()
        val actions = VinActions(read = { garage.readTypedVin(jeep, it) }, onType = { events += it })
        compose.setContent { OttoTheme { PhotoApps().Provide { VinSheet(null, actions, onDismiss = { events += "closed" }, reader) } } }
        compose.onNodeWithText("Scan with camera").performClick()
        compose.runOnIdle { reader.answers("19XFC2F59GE000002") }
        compose.onNodeWithText("Check it against the car before you save.").assertExists()
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("19XFC2F59GE000002", "closed"), events)
    }
}
