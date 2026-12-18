package app.otto.voice

import app.otto.ui.RecordingRouting
import app.otto.ui.RecordingSpeaker
import app.otto.ui.carTools
import app.otto.ui.fakeVendors
import app.otto.ui.noGuestReads
import app.otto.ui.oneClipEach
import app.otto.ui.rememberNothing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CurrentCallTest {
    private fun call(mode: AudioMode) = OttoCall(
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

    @Test
    fun callingFollowsTheCallFromStartToHangUp() = runTest {
        val calls = CurrentCall(backgroundScope, { mode, _ -> call(mode) }, VoiceLog {}, forgetLeftoverShot = {}, keep = {}, now = { Instant.fromEpochMilliseconds(0) })
        val calling = calls.calling.stateIn(backgroundScope, SharingStarted.Eagerly, null)
        runCurrent()
        assertEquals(false, calling.value)
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(true, calling.value)
        calls.end()
        runCurrent()
        assertEquals(false, calling.value)
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(true, calling.value)
        calls.close()
        runCurrent()
        assertEquals(false, calling.value)
    }
}
