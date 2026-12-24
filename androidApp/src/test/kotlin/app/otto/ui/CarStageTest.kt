package app.otto.ui

import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val taps = mutableListOf<String>()

    private fun show(photo: CarPhoto? = null) = compose.setContent {
        OttoTheme { CarStage("Moose", photo, actions) }
    }

    private val actions = CarPhotoActions(onChosen = {}, onRemove = { taps += "remove" }, onNoPhotoApp = {}, onCameraRefused = {})

    @Test
    fun withNoPictureOneCanBeChosenAndTakenOnlyWithACamera() {
        show()
        compose.onNodeWithText("Add photo").performClick()
        compose.onNodeWithText("Gallery").assertExists()
        compose.onNodeWithText("Camera").assertDoesNotExist()
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithACameraCanTakeTheCarsPhoto() {
        shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        show()
        compose.onNodeWithText("Add photo").performClick()
        compose.onNodeWithText("Camera").assertExists()
    }

    @Test
    fun aPictureFillsTheStageAndCanBeRemoved() {
        show(carPhoto())
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Photo of Moose").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Add photo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.onNodeWithText("Remove").performClick()
        assertEquals(listOf("remove"), taps)
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }
}
