package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.VoiceLog
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CallRouteTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val chatOnly = CallScreenState(CallState.Listening, emptyList(), AudioMode.ChatOnly)
    private val viewModel = CallViewModel(newCall = { error("no call in this test") }, log = VoiceLog {}, forgetLeftoverShot = {})

    @Test
    fun micAccessGivenInTheAppSettingsShowsWhenTheUserComesBack() {
        val app = compose.activity.application
        shadowOf(app).denyPermissions(MIC_PERMISSION)
        compose.setContent { OttoTheme { CallRoute(viewModel, chatOnly) } }
        compose.onNodeWithText(MIC_OFF, substring = true).assertExists()
        shadowOf(app).grantPermissions(MIC_PERMISSION)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText(MIC_OFF, substring = true).assertDoesNotExist()
    }

    private companion object {
        const val MIC_OFF = "Speaker and Earpiece need the microphone"
    }
}
