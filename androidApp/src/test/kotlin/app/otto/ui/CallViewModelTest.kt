package app.otto.ui

import app.otto.voice.AudioMode
import app.otto.voice.AudioWindow
import app.otto.voice.CallAudio
import app.otto.voice.CallState
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import app.otto.voice.Microphone
import app.otto.voice.OttoCall
import app.otto.voice.SnapshotCarTools
import app.otto.voice.Speaker
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.VoiceLog
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CallViewModelTest {
    private val main = StandardTestDispatcher()
    private val speaker = RecordingSpeaker()
    private val routing = RecordingRouting()
    private val log = mutableListOf<String>()
    private val gti = CarSnapshot.Scanned(
        "GTI",
        Instant.parse("2026-12-11T08:00:00Z"),
        listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1")),
        emptyList(),
    )

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.viewModel(microphone: Flow<AudioWindow> = emptyFlow(), speaker: Speaker = this@CallViewModelTest.speaker) = CallViewModel(
        newCall = { mode ->
            OttoCall(
                mode,
                CallAudio(Microphone { microphone }, speaker, routing),
                fakeVendors(),
                SnapshotCarTools(MutableStateFlow(gti)),
                rememberNothing,
                VoiceLog { log += it },
                testScheduler.timeSource,
                Random(1),
            )
        },
        log = VoiceLog { log += it },
    )

    @Test
    fun startingACallShowsOttoPickingUpOnTheSpeaker() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(CallState.Listening, screen.call)
        assertEquals(AudioMode.Speaker, screen.mode)
        assertEquals(listOf(TranscriptLine(Who.Otto, speaker.clips.single().words)), screen.transcript)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker), routing.routed)
        calls.hangUp()
    }

    @Test
    fun aTypedQuestionIsAnsweredFromTheSelectedCar() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.ChatOnly)
        runCurrent()
        calls.type("Any codes?")
        advanceTimeBy(5_000)
        val screen = checkNotNull(calls.screen.value)
        assertEquals(Who.Otto, screen.transcript.first().who)
        assertEquals(
            listOf(Who.User to "Any codes?", Who.Otto to "The GTI has P0420."),
            screen.transcript.drop(1).map { it.who to it.text },
        )
        assertEquals(CallState.Listening, screen.call)
        assertEquals(emptyList(), speaker.clips)
        calls.hangUp()
    }

    @Test
    fun switchingTheAudioModeShowsAndRoutesIt() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.switchTo(AudioMode.Earpiece)
        runCurrent()
        assertEquals(AudioMode.Earpiece, calls.screen.value?.mode)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker, AudioMode.Earpiece), routing.routed)
        calls.hangUp()
    }

    @Test
    fun hangingUpClosesTheCallAndReleasesTheAudio() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.hangUp()
        runCurrent()
        assertNull(calls.screen.value)
        assertEquals(null, routing.routed.last())
    }

    @Test
    fun endingACallKeepsItsTranscriptOnScreenAndReleasesTheAudio() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.end()
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(CallState.Ended, screen.call)
        assertEquals(listOf(Who.Otto), screen.transcript.map { it.who })
        assertEquals(null, routing.routed.last())
    }

    @Test
    fun aCallThatBreaksShowsAsDroppedAndIsLogged() = runTest(main) {
        val calls = viewModel(microphone = flow { error("the microphone did not open") })
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(CallState.Dropped, calls.screen.value?.call)
        assertTrue(log.any { "call dropped" in it && "the microphone did not open" in it }, "log $log")
        assertEquals(null, routing.routed.last())
        calls.hangUp()
        runCurrent()
        assertNull(calls.screen.value)
    }

    @Test
    fun aSpeakerThatBreaksDropsTheCallAndIsLogged() = runTest(main) {
        val calls = viewModel(speaker = BrokenSpeaker())
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(CallState.Dropped, calls.screen.value?.call)
        assertTrue(log.any { "call dropped" in it && "the speaker failed" in it }, "log $log")
        assertEquals(null, routing.routed.last())
    }
}
