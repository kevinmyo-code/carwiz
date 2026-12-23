package app.otto.ui

import android.content.pm.PackageManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.storage.CarPhoto
import app.otto.theme.OttoTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CarStageTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show(photo: CarPhoto? = null, onOpen3d: (() -> Unit)? = null) = compose.setContent {
        OttoTheme { CarStage("Corolla", photo, CarPhotoActions(onChosen = {}, onRemove = { taps += "remove" }, onNoPhotoApp = {}, onCameraRefused = {}), onOpen3d) }
    }

    @Test
    fun withNoPictureOneCanBeChosenAndTakenOnlyWithACamera() {
        show()
        compose.onNodeWithText("Add a photo").performClick()
        compose.onNodeWithText("Choose a photo").assertExists()
        compose.onNodeWithText("Take a photo").assertDoesNotExist()
        compose.onNodeWithText("Remove photo").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithACameraCanTakeTheCarsPhoto() {
        shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        show()
        compose.onNodeWithText("Add a photo").performClick()
        compose.onNodeWithText("Take a photo").assertExists()
    }

    @Test
    fun aPictureFillsTheStageAndCanBeRemoved() {
        show(carPhoto())
        compose.onNodeWithText("Add a photo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.onNodeWithText("Remove photo").performClick()
        assertEquals(listOf("remove"), taps)
        compose.onNodeWithText("Remove photo").assertDoesNotExist()
    }

    @Test
    fun the3dCarIsOfferedUnderThePictureOnlyWhereItIsOpen() {
        show(carPhoto(), onOpen3d = { taps += "3d" })
        compose.onNodeWithText("Turn it into a 3D car").performClick()
        assertEquals(listOf("3d"), taps)
    }

    @Test
    fun without3dNothingOffersIt() {
        show(carPhoto())
        compose.onNodeWithText("3D", substring = true).assertDoesNotExist()
    }
}
