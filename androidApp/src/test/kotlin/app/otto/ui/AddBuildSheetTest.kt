package app.otto.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.Garage
import app.otto.garage.checkBuildSheet
import app.otto.model.CarId
import app.otto.model.FactoryOption
import app.otto.model.PrintedSheet
import app.otto.photo.PhotoText
import app.otto.photo.PhotoTextProblem
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AddBuildSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val sedan = CarId("sedan")
    private val garage = Garage().add(sedan, "Sedan", corollaVin)
    private val saved = mutableListOf<PrintedSheet>()
    private var closed = 0
    private val phone = PhotoApps()
    private val reader = HeldReader()
    private val screen = StateRestorationTester(compose)

    private fun show() {
        thisPhoneHasACamera()
        screen.setContent {
            OttoTheme {
                phone.Provide { AddBuildSheet(BuildSheetActions(synced = false, { garage.checkBuildSheet(sedan, it) }, { saved += it }, {}), onDismiss = { closed++ }, reader) }
            }
        }
    }

    private fun paste(text: String) {
        compose.onNode(hasSetTextAction()).performTextReplacement(text)
        compose.onNodeWithText("Find the options").performClick()
    }

    private fun reads(text: PhotoText) {
        compose.runOnIdle { reader.answers(text) }
        compose.waitForIdle()
    }

    private fun save() = compose.onNodeWithText("Save")

    private fun options(vararg options: Pair<String?, String>) = options.map { (code, name) -> FactoryOption.of(code, name)!! }

    @Test
    fun aPastedListIsCheckedLineByLineAndSaved() {
        show()
        compose.onNodeWithText("Find the options").assertIsNotEnabled()
        paste("S205A Automatic gearbox\nS248A Heated steering wheel\nCall us today")
        compose.onNodeWithText("Check the options").assertExists()
        compose.onNodeWithContentDescription("Remove Call us today").performScrollTo().performClick()
        compose.onNodeWithText("Call us today").assertDoesNotExist()
        save().performClick()
        assertEquals(listOf(PrintedSheet(options("205" to "Automatic gearbox", "248" to "Heated steering wheel"))), saved)
        assertEquals(1, closed)
    }

    @Test
    fun aPhotoOfTheWindowStickerGivesTheOptions() {
        show()
        compose.onNodeWithText("Take a photo").performClick()
        compose.onNodeWithText("Reading the photo").assertExists()
        reads(PhotoText(listOf("Twin panel moonroof $1,495", "Tow package $995")))
        save().performClick()
        assertEquals(listOf(PrintedSheet(options(null to "Twin panel moonroof", null to "Tow package"))), saved)
    }

    @Test
    fun aPhotoFromTheGalleryGivesTheOptions() {
        show()
        compose.onNodeWithText("Choose a photo").performClick()
        compose.runOnIdle { assertEquals(listOf(pickedFromGallery), reader.asked) }
        reads(PhotoText(listOf("Sunroof")))
        compose.onNodeWithText("Sunroof").assertExists()
    }

    @Test
    fun aPhotoWithNoOptionsSaysSoAndStaysReadyForAnother() {
        show()
        compose.onNodeWithText("Choose a photo").performClick()
        reads(PhotoText(listOf("$1,200")))
        compose.onNodeWithText("Otto found no options in that.", substring = true).assertExists()
        paste("Sunroof")
        compose.onNodeWithText("Check the options").assertExists()
    }

    @Test
    fun aPhotoThatCouldNotBeReadIsNotTakenForOneWithNoOptions() {
        show()
        compose.onNodeWithText("Choose a photo").performClick()
        reads(PhotoText(listOf("2T1BURHE0JC000001"), PhotoTextProblem.Unreadable))
        compose.onNodeWithText("Otto could not open that photo.", substring = true).assertExists()
        compose.onNodeWithText("Otto found no options in that.", substring = true).assertDoesNotExist()
    }

    @Test
    fun aSheetThatNamesAnotherVinSaysSoAndIsSavedOnlyOnceItIsClaimed() {
        show()
        paste("VIN 19XFC2F59GE000002\nSunroof")
        compose.onNodeWithText("This sheet names a different VIN, ending 0002. Yours ends 0001.").assertExists()
        save().assertDoesNotExist()
        compose.onNodeWithText("It is this car").performClick()
        assertEquals(listOf(PrintedSheet(options(null to "Sunroof"), vin = null)), saved)
    }

    @Test
    fun aSheetWithEveryOptionRemovedCannotBeSaved() {
        show()
        paste("Sunroof")
        save().assertIsEnabled()
        compose.onNodeWithContentDescription("Remove Sunroof").performClick()
        save().assertIsNotEnabled()
    }

    @Test
    fun aListTooLongToKeepSaysHowMuchWasLeftOut() {
        show()
        paste(List(PrintedSheet.MOST_OPTIONS + 7) { "Option pack number $it" }.joinToString("\n"))
        compose.onNodeWithText("7 more lines did not fit.").assertExists()
    }

    @Test
    fun aRotationKeepsTheReviewAsItWas() {
        show()
        paste("VIN 2T1BURHE0JC000001\nS205A Automatic gearbox\nSunroof\nCall us today")
        compose.onNodeWithContentDescription("Remove Call us today").performScrollTo().performClick()
        screen.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Call us today").assertDoesNotExist()
        save().performClick()
        assertEquals(listOf(PrintedSheet(options("205" to "Automatic gearbox", null to "Sunroof"), corollaVin)), saved)
    }

    @Test
    fun cancelSavesNothing() {
        show()
        paste("Sunroof")
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0 to 1, saved.size to closed)
    }
}
