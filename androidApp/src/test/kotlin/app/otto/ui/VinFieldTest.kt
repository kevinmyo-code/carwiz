package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.otto.photo.PhotoText
import app.otto.photo.PhotoTextProblem
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VinFieldTest {
    @get:Rule
    val compose = createComposeRule()

    private val phone = PhotoApps()
    private val reader = HeldReader()
    private val screen = StateRestorationTester(compose)
    private var typed by mutableStateOf("")
    private var shown by mutableStateOf(true)

    private fun show() {
        thisPhoneHasACamera()
        screen.setContent {
            OttoTheme { phone.Provide { if (shown) VinField(typed, { typed = it }, help = "17 characters", isError = false, reader = reader) } }
        }
    }

    private fun scan() = compose.onNodeWithText("Scan with camera").performClick()

    private fun says(text: String) = compose.onNodeWithText(text, substring = true).assertExists()

    private fun reads(text: PhotoText) {
        compose.runOnIdle { reader.answers(text) }
        compose.waitForIdle()
    }

    private fun reads(vararg lines: String) = reads(PhotoText(lines.toList()))

    @Test
    fun theVinInThePhotoLandsInTheBoxToBeChecked() {
        show()
        says("Take a photo of the VIN on the door jamb")
        scan()
        compose.onNodeWithText("Reading the photo").assertIsNotEnabled()
        reads("MFD BY FORD MOTOR CO", "VIN: 1FTEW1EG0GZ000000")
        assertEquals("1FTEW1EG0GZ000000", typed)
        says("Check it against the car before you save.")
    }

    @Test
    fun aCorrectedScanNoLongerAsksToBeChecked() {
        show()
        scan()
        reads("1FTEW1EG0GZ000000")
        compose.onNode(hasSetTextAction()).performTextReplacement("1FTEW1EG0GZ000001")
        compose.onNodeWithText("Check it against the car before you save.").assertDoesNotExist()
    }

    @Test
    fun aPhotoWithNoVinSaysSoAndKeepsWhatWasTyped() {
        typed = "1FTEW"
        show()
        scan()
        reads("SUNROOF")
        assertEquals("1FTEW", typed)
        says("No VIN found in that photo.")
        compose.onNode(hasSetTextAction()).performTextReplacement("1FTEW1")
        compose.onNodeWithText("No VIN found in that photo.", substring = true).assertDoesNotExist()
    }

    @Test
    fun aPhotoThatCouldNotBeReadIsNotTakenForOneWithNoVin() {
        show()
        scan()
        reads(PhotoText(emptyList(), PhotoTextProblem.Unreadable))
        says("Otto could not open that photo.")
        scan()
        reads("1FTEW1EG0GZ000000")
        assertEquals("1FTEW1EG0GZ000000", typed)
    }

    @Test
    fun aReaderThatIsStillDownloadingAsksForAnotherTry() {
        show()
        scan()
        reads(PhotoText(emptyList(), PhotoTextProblem.NotReady))
        says("Otto is still getting his photo reader.")
        scan()
        reads("1FTEW1EG0GZ000000")
        assertEquals("1FTEW1EG0GZ000000", typed)
    }

    @Test
    fun aVinFromTheBarcodeCountsEvenWhenThePrintCouldNotBeRead() {
        show()
        scan()
        reads(PhotoText(listOf("1FTEW1EG0GZ000000"), PhotoTextProblem.NotReady))
        assertEquals("1FTEW1EG0GZ000000", typed)
        says("Check it against the car before you save.")
    }

    @Test
    fun aRefusedCameraSaysSoAndReadsNothing() {
        phone.allowsCamera = false
        show()
        scan()
        says("Otto can't open the camera without your permission.")
        assertEquals(emptyList(), reader.asked)
    }

    @Test
    fun thePhotoIsReadOnceAndThenDeleted() {
        show()
        scan()
        assertTrue(phone.shot.exists())
        reads("1FTEW1EG0GZ000000")
        assertEquals(1, reader.asked.size)
        assertFalse(phone.shot.exists())
    }

    @Test
    fun leavingWhileThePhotoIsReadDeletesItToo() {
        show()
        scan()
        compose.runOnIdle { shown = false }
        compose.waitForIdle()
        assertFalse(phone.shot.exists())
    }

    @Test
    fun aRotationWhileThePhotoIsReadStillFillsTheBox() {
        show()
        scan()
        screen.emulateSavedInstanceStateRestore()
        reads("1FTEW1EG0GZ000000")
        assertEquals("1FTEW1EG0GZ000000", typed)
        says("Check it against the car before you save.")
    }

    @Test
    fun aCameraClosedWithoutAPhotoChangesNothing() {
        phone.takes = false
        show()
        scan()
        assertEquals(0, reader.asked.size)
        says("Take a photo of the VIN on the door jamb")
    }

    @Test
    fun aPhoneWithNoCameraAppSaysSo() {
        phone.installed = false
        show()
        scan()
        says("No app on this phone can do that.")
    }

    @Test
    fun aPhoneWithNoCameraOffersOnlyTheBox() {
        show()
        shown = false
        compose.waitForIdle()
        thisPhoneHasACamera(false)
        shown = true
        compose.onNode(hasSetTextAction()).assertExists()
        compose.onNodeWithText("Scan with camera").assertDoesNotExist()
        compose.onNodeWithText("Take a photo of the VIN", substring = true).assertDoesNotExist()
    }
}
