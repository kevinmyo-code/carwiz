package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CallPhotoButtonTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var choosing = 0
    private val notChosen = mutableListOf<PhotoTrouble?>()

    @Test
    fun aPhoneWithNoAppToPickAPhotoGetsANoticeNotACrash() {
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)
        compose.setContent {
            OttoTheme { CallPhotoButton(onChoosing = { choosing++ }, onChosen = {}, onNotChosen = { notChosen += it }) }
        }
        compose.onNodeWithText("Photo").performClick()
        compose.onNodeWithText("Choose a photo").performClick()
        assertEquals(1, choosing)
        assertEquals(listOf<PhotoTrouble?>(PhotoTrouble.NoPhotoApp), notChosen)
    }
}
