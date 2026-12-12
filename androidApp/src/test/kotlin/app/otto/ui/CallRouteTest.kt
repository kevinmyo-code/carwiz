package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.CallAudio
import app.otto.voice.CarSnapshot
import app.otto.voice.CurrentCall
import app.otto.voice.Microphone
import app.otto.voice.OttoCall
import app.otto.voice.SnapshotCarTools
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CallRouteTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val chatOnly = CallScreenState(CallState.Listening, emptyList(), AudioMode.ChatOnly, length = { Duration.ZERO })
    private val viewModel = CallViewModel(
        CurrentCall(MainScope(), newCall = { error("no call in this test") }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST }),
        VoiceLog {},
    )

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

    @Test
    fun leavingTheAppKeepsTheCall() {
        val current = CurrentCall(MainScope(), newCall = ::chatCall, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        val calls = CallViewModel(current, VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        compose.setContent { OttoTheme { CallRoute(calls, chatOnly) } }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.waitForIdle()
        assertFalse(checkNotNull(current.call.value).state.value.over)
        current.close()
    }

    @Test
    fun backLeavesTheCallScreenAndKeepsTheCall() {
        val current = CurrentCall(MainScope(), newCall = ::chatCall, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        val calls = CallViewModel(current, VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        compose.setContent { OttoTheme { CallRoute(calls, chatOnly) } }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertFalse(calls.shown.value)
        assertFalse(checkNotNull(current.call.value).state.value.over)
        current.close()
    }

    @Test
    fun backOnAnEndedCallClosesIt() {
        val current = CurrentCall(MainScope(), newCall = ::chatCall, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        val calls = CallViewModel(current, VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        current.end()
        compose.setContent { OttoTheme { CallRoute(calls, chatOnly.copy(call = CallState.Ended)) } }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertNull(current.call.value)
    }

    private fun chatCall(mode: AudioMode) = OttoCall(
        mode,
        CallAudio(Microphone { emptyFlow() }, RecordingSpeaker(), RecordingRouting()),
        fakeVendors(),
        oneClipEach(),
        SnapshotCarTools(MutableStateFlow(CarSnapshot.NoCar)),
        rememberNothing,
        VoiceLog {},
    )

    private companion object {
        const val MIC_OFF = "Speaker and Earpiece need the microphone"
    }
}
