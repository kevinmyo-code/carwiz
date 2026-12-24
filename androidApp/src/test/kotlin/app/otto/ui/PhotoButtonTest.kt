package app.otto.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhotoButtonTest {
    @get:Rule
    val compose = createComposeRule()

    private var cameras = 0
    private var galleries = 0

    @Test
    fun thePhotoButtonOffersTheCameraAndTheGallery() {
        compose.setContent { OttoTheme { PhotoButton(onCamera = { cameras++ }, onGallery = { galleries++ }) } }
        compose.onNodeWithText("Photo").performClick()
        compose.onNodeWithText("Camera").performClick()
        compose.onNodeWithText("Photo").performClick()
        compose.onNodeWithText("Gallery").performClick()
        assertEquals(1 to 1, cameras to galleries)
        compose.onNodeWithText("Camera").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithNoCameraOffersOnlyTheGallery() {
        compose.setContent { OttoTheme { PhotoButton(onCamera = null, onGallery = { galleries++ }) } }
        compose.onNodeWithText("Photo").performClick()
        compose.onNodeWithText("Camera").assertDoesNotExist()
        compose.onNodeWithText("Gallery").performClick()
        assertEquals(1, galleries)
    }
}
