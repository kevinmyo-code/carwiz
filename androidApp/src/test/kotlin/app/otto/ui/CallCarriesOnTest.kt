package app.otto.ui

import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import app.otto.ble.bluetoothPermissions
import app.otto.cartools.BluetoothRequest
import app.otto.theme.OttoTheme
import app.otto.voice.AdapterSetup
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallLog
import app.otto.voice.CurrentCall
import app.otto.voice.LanguageModel
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.Microphone
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.SetupResult
import app.otto.voice.SetupRetry
import app.otto.voice.SetupStop
import app.otto.voice.VoiceLog
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.toJavaDuration
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CallCarriesOnTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bluetooth = BluetoothRequest()
    private val setup = CountedSetup(SetupResult.Stopped(SetupStop.PermissionMissing), SetupResult.Connected("OBDLink CX", emptyList()))
    private val retry = SetupRetry(setup)
    private val model = RecordedModel()
    private lateinit var current: CurrentCall
    private lateinit var calls: CallViewModel

    @AfterTest
    fun hangUp() = current.close()

    @Test
    fun allowingThePromptConnectsOnceAndGivesOttoOneTurnWithTheResult() {
        liveCallScreen()
        runBlocking { retry.connect() }
        bluetooth.missing()
        compose.waitForIdle()
        grantAndAnswer()
        assertEquals(2, setup.asked)
        assertEquals(1, carriedTurns())
    }

    @Test
    fun allowingItInTheAppSettingsConnectsOnceAndGivesOttoOneTurnWhenTheUserComesBack() {
        liveCallScreen()
        runBlocking { retry.connect() }
        bluetooth.missing()
        compose.waitForIdle()
        answer(PackageManager.PERMISSION_DENIED)
        assertEquals(0, carriedTurns())
        shadowOf(compose.activity.application).grantPermissions(*bluetoothPermissions().toTypedArray())
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertEquals(2, setup.asked)
        assertEquals(1, carriedTurns())
    }

    @Test
    fun turningThePromptDownLeavesTheNextTurnWithoutAConnect() {
        liveCallScreen()
        runBlocking { retry.connect() }
        bluetooth.missing()
        compose.waitForIdle()
        answer(PackageManager.PERMISSION_DENIED, askAgain = true)
        calls.type("How is my oil?")
        untilTheModelHears(ModelMessage.UserSaid("How is my oil?"))
        compose.waitForIdle()
        assertEquals(1, setup.asked)
        assertEquals(0, carriedTurns())
    }

    private fun untilTheModelHears(turn: ModelMessage.UserSaid) {
        repeat(100) {
            if (model.asked.any { turn in it.conversation }) return
            shadowOf(Looper.getMainLooper()).idleFor(100.milliseconds.toJavaDuration())
            compose.waitForIdle()
        }
        error("the model never heard $turn")
    }

    private fun carriedTurns(): Int = model.asked.count { request -> request.conversation.any { it is ModelMessage.AppRan } && request.conversation.lastOrNull() is ModelMessage.AppRan }

    private fun liveCallScreen() {
        val app = compose.activity.application
        shadowOf(app).denyPermissions(*bluetoothPermissions().toTypedArray())
        shadowOf(app).grantPermissions(MIC_PERMISSION)
        current = CurrentCall(MainScope(), newCall = { mode, _ -> chatCall(mode) }, log = VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.DISTANT_PAST })
        calls = CallViewModel(current, bluetooth, retry, VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        compose.setContent {
            val screen by calls.screen.collectAsState()
            OttoTheme {
                CallBluetoothPrompt(calls, screen)
                screen?.let { CallRoute(calls, it) }
            }
        }
        compose.waitForIdle()
    }

    private fun grantAndAnswer() {
        shadowOf(compose.activity.application).grantPermissions(*bluetoothPermissions().toTypedArray())
        answer(PackageManager.PERMISSION_GRANTED)
    }

    private fun answer(result: Int, askAgain: Boolean = false) {
        val asked = checkNotNull(shadowOf(compose.activity).lastRequestedPermission)
        asked.requestedPermissions.forEach { shadowOf(compose.activity.packageManager).setShouldShowRequestPermissionRationale(it, askAgain) }
        compose.runOnUiThread {
            compose.activity.onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions, IntArray(asked.requestedPermissions.size) { result })
        }
        compose.waitForIdle()
    }

    private fun chatCall(mode: AudioMode) = OttoCall(
        mode,
        CallAudio(Microphone { emptyFlow() }, RecordingSpeaker(), RecordingRouting()),
        fakeVendors(model),
        oneClipEach(),
        carTools(setup = retry),
        noGuestReads,
        NoKnowledge,
        rememberNothing,
        CallLog(VoiceLog {}),
        { TimeZone.UTC },
    )

    private class CountedSetup(private vararg val results: SetupResult) : AdapterSetup {
        var asked = 0

        override suspend fun connect(): SetupResult = results[asked++]
    }

    private class RecordedModel : LanguageModel {
        val asked = mutableListOf<ModelRequest>()

        override suspend fun warmUp() = Unit

        override fun stream(request: ModelRequest): Flow<ModelEvent> {
            asked += request
            return flowOf(ModelEvent.Text("Okay."))
        }
    }
}
