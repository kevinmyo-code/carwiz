package app.otto.ui

import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import app.otto.ble.bluetoothPermissions
import app.otto.cartools.BluetoothAsk
import app.otto.cartools.BluetoothRequest
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallLog
import app.otto.voice.CallState
import app.otto.voice.CurrentCall
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.Microphone
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.SetupRetry
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CallRouteTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val chatOnly = CallScreenState(CallState.Listening, emptyList(), AudioMode.ChatOnly, length = { Duration.ZERO })
    private val bluetooth = BluetoothRequest()
    private lateinit var calls: CallViewModel
    private val routeShown = mutableStateOf(true)
    private val viewModel = CallViewModel(
        CurrentCall(MainScope(), newCall = { _, _ -> error("no call in this test") }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST }),
        bluetooth,
        SetupRetry(NoAdapterSetup),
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
    fun theChatKeyOpensAndClosesTheChatOnAVoiceCall() {
        val speaking = chatOnly.copy(mode = AudioMode.Speaker, transcript = listOf(TranscriptLine(Who.Otto, "Otto here!")))
        compose.setContent { OttoTheme { CallRoute(viewModel, speaking) } }
        compose.onNodeWithText("Message Otto").assertDoesNotExist()
        compose.onNodeWithText("Chat").performClick()
        compose.onNodeWithText("Otto here!").assertExists()
        compose.onNodeWithText("Message Otto").assertExists()
        compose.onNodeWithText("Speaker").assertIsOn()
        compose.onNodeWithText("Chat").performClick()
        compose.onNodeWithText("Message Otto").assertDoesNotExist()
    }

    @Test
    fun leavingTheAppKeepsTheCall() {
        val current = CurrentCall(MainScope(), newCall = { mode, _ -> chatCall(mode) }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        val calls = CallViewModel(current, bluetooth, SetupRetry(NoAdapterSetup), VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        compose.setContent { OttoTheme { CallRoute(calls, chatOnly) } }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.waitForIdle()
        assertFalse(checkNotNull(current.call.value).state.value.over)
        current.close()
    }

    @Test
    fun backLeavesTheCallScreenAndKeepsTheCall() {
        val current = CurrentCall(MainScope(), newCall = { mode, _ -> chatCall(mode) }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        val calls = CallViewModel(current, bluetooth, SetupRetry(NoAdapterSetup), VoiceLog {})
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
        val current = CurrentCall(MainScope(), newCall = { mode, _ -> chatCall(mode) }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        val calls = CallViewModel(current, bluetooth, SetupRetry(NoAdapterSetup), VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        current.end()
        compose.setContent { OttoTheme { CallRoute(calls, chatOnly.copy(call = CallState.Ended)) } }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertNull(current.call.value)
    }

    @Test
    fun aToolStoppedByTheMissingBluetoothPermissionShowsAndroidsPromptOnTheCallScreen() {
        shadowOf(compose.activity.application).denyPermissions(*bluetoothPermissions().toTypedArray())
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        assertEquals(bluetoothPermissions(), shadowOf(compose.activity).lastRequestedPermission?.requestedPermissions?.toList())
        compose.onNodeWithText(APP_SETTINGS).assertDoesNotExist()
        current.close()
    }

    @Test
    fun aMinimisedCallStillShowsAndroidsBluetoothPrompt() {
        val current = liveCallScreen()
        routeShown.value = false
        compose.waitForIdle()
        bluetooth.missing()
        compose.waitForIdle()
        assertEquals(bluetoothPermissions(), shadowOf(compose.activity).lastRequestedPermission?.requestedPermissions?.toList())
        current.close()
    }

    @Test
    fun aBluetoothPermissionTurnedDownForGoodOffersTheAppSettings() {
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        answerThePrompt(askAgain = false)
        compose.onNodeWithText(IN_SETTINGS).assertExists()
        compose.onNodeWithText("tell Otto", substring = true).assertDoesNotExist()
        compose.onNodeWithText(APP_SETTINGS).performScrollTo().performClick()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, shadowOf(compose.activity).nextStartedActivity?.action)
        assertEquals(BluetoothAsk.InSettings, bluetooth.ask.value)
        current.close()
    }

    @Test
    fun aBluetoothPermissionTurnedDownOnceAsksAgainNextTimeInsteadOfOfferingTheSettings() {
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        answerThePrompt(askAgain = true)
        compose.onNodeWithText(APP_SETTINGS).assertDoesNotExist()
        assertEquals(BluetoothAsk.Nothing, bluetooth.ask.value)
        current.close()
    }

    @Test
    fun theSettingsButtonGoesOnceTheUserAllowsBluetoothInTheAppSettings() {
        val app = compose.activity.application
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        answerThePrompt(askAgain = false)
        compose.onNodeWithText(APP_SETTINGS).assertExists()
        shadowOf(app).grantPermissions(*bluetoothPermissions().toTypedArray())
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText(APP_SETTINGS).assertDoesNotExist()
        assertEquals(BluetoothAsk.Nothing, bluetooth.ask.value)
        current.close()
    }

    @Test
    fun aSecondStopWhileThePromptIsUpShowsNoSecondPrompt() {
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        val first = shadowOf(compose.activity).lastRequestedPermission
        routeShown.value = false
        compose.waitForIdle()
        routeShown.value = true
        compose.waitForIdle()
        bluetooth.missing()
        compose.waitForIdle()
        assertSame(first, shadowOf(compose.activity).lastRequestedPermission)
        current.close()
    }

    @Test
    fun aPromptThatEndsWithNoAnswerIsNotReadAsARefusalAndAsksAgainNextTime() {
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        val first = shadowOf(compose.activity).lastRequestedPermission
        answerThePrompt(askAgain = false, answered = false)
        compose.onNodeWithText(APP_SETTINGS).assertDoesNotExist()
        bluetooth.missing()
        compose.waitForIdle()
        assertNotSame(first, shadowOf(compose.activity).lastRequestedPermission)
        current.close()
    }

    @Test
    fun aNewCallAsksOnceAgainAfterARefusalForGood() {
        val current = liveCallScreen()
        bluetooth.missing()
        compose.waitForIdle()
        val first = shadowOf(compose.activity).lastRequestedPermission
        answerThePrompt(askAgain = false)
        current.close()
        compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
        compose.waitForIdle()
        compose.onNodeWithText(APP_SETTINGS).assertDoesNotExist()
        bluetooth.missing()
        compose.waitForIdle()
        assertNotSame(first, shadowOf(compose.activity).lastRequestedPermission)
        current.close()
    }

    private fun liveCallScreen(): CurrentCall {
        val app = compose.activity.application
        shadowOf(app).denyPermissions(*bluetoothPermissions().toTypedArray())
        shadowOf(app).grantPermissions(MIC_PERMISSION)
        val current = CurrentCall(MainScope(), newCall = { mode, _ -> chatCall(mode) }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        calls = CallViewModel(current, bluetooth, SetupRetry(NoAdapterSetup), VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        compose.setContent {
            val screen by calls.screen.collectAsState()
            OttoTheme {
                CallBluetoothPrompt(calls, screen)
                screen?.takeIf { routeShown.value }?.let { CallRoute(calls, it) }
            }
        }
        compose.waitForIdle()
        return current
    }

    private fun answerThePrompt(askAgain: Boolean, answered: Boolean = true) {
        val asked = checkNotNull(shadowOf(compose.activity).lastRequestedPermission)
        asked.requestedPermissions.forEach { shadowOf(compose.activity.packageManager).setShouldShowRequestPermissionRationale(it, askAgain) }
        val names = if (answered) asked.requestedPermissions else emptyArray()
        compose.runOnUiThread {
            compose.activity.onRequestPermissionsResult(asked.requestCode, names, IntArray(names.size) { PackageManager.PERMISSION_DENIED })
        }
        compose.waitForIdle()
        shadowOf(compose.activity).clearNextStartedActivities()
    }

    private fun chatCall(mode: AudioMode) = OttoCall(
        mode,
        CallAudio(Microphone { emptyFlow() }, RecordingSpeaker(), RecordingRouting()),
        fakeVendors(),
        oneClipEach(),
        carTools(),
        noGuestReads,
        NoKnowledge,
        rememberNothing,
        CallLog(VoiceLog {}),
        { TimeZone.UTC },
    )

    private companion object {
        const val MIC_OFF = "Speaker needs the microphone"
        const val APP_SETTINGS = "App settings"
        const val IN_SETTINGS = "Allow it in the app settings, under Permissions."
    }
}
