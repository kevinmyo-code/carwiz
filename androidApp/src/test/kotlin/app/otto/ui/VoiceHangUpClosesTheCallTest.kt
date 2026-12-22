package app.otto.ui

import app.otto.cartools.BluetoothRequest
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallLog
import app.otto.voice.CurrentCall
import app.otto.voice.LanguageModel
import app.otto.voice.Microphone
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.SetupRetry
import app.otto.voice.VoiceLog
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceHangUpClosesTheCallTest {
    private val main = StandardTestDispatcher()

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private object HangsUp : LanguageModel {
        override suspend fun warmUp() = Unit

        override fun stream(request: ModelRequest): Flow<ModelEvent> = flowOf(ModelEvent.ToolCall("control_app", mapOf("action" to "hang_up")))
    }

    @Test
    fun theCallScreenClosesAfterAVoiceHangUpAsAfterTheButton() = runTest(main) {
        val current = CurrentCall(
            scope = backgroundScope,
            newCall = { mode, _ ->
                OttoCall(
                    mode, CallAudio(Microphone { emptyFlow() }, RecordingSpeaker(), RecordingRouting()), fakeVendors(HangsUp), oneClipEach(), carTools(), noGuestReads,
                    NoKnowledge, rememberNothing, CallLog(VoiceLog {}), { TimeZone.UTC }, testScheduler.timeSource,
                )
            },
            log = VoiceLog {},
            forgetLeftoverShot = {},
            keep = {},
            now = { Instant.DISTANT_PAST },
        )
        val calls = CallViewModel(current, BluetoothRequest(), SetupRetry(NoAdapterSetup), VoiceLog {})
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        assertTrue(calls.shown.value)
        calls.type("Hang up.")
        delay(10_000)
        assertFalse(calls.shown.value)
        assertNull(current.call.value)
    }
}
