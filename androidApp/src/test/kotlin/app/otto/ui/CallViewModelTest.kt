package app.otto.ui

import app.otto.voice.AudioMode
import app.otto.voice.AudioWindow
import app.otto.voice.CallAudio
import app.otto.voice.CallState
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import app.otto.voice.Microphone
import app.otto.voice.OttoCall
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.SnapshotCarTools
import app.otto.voice.Speaker
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.VoiceLog
import java.io.IOException
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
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

    private val aPhoto = Photo(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()), PhotoType.Jpeg)

    private var leftoverShotsForgotten = 0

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
        forgetLeftoverShot = { leftoverShotsForgotten++ },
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
    fun aPhotoIsSentToOttoAndLoggedWithoutItsBytes() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.photoChosen { aPhoto }
        advanceTimeBy(5_000)
        val screen = checkNotNull(calls.screen.value)
        assertEquals(TranscriptLine(Who.User, "", aPhoto), screen.transcript[1])
        assertEquals("The GTI has P0420.", screen.transcript[2].text)
        assertTrue("photo sent: image/jpeg photo of 4 bytes" in log, "log $log")
        calls.hangUp()
    }

    @Test
    fun takingAPhotoLeavesTheScreenButKeepsTheCallSoThePhotoReachesOtto() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.choosingPhoto()
        calls.leave()
        runCurrent()
        assertEquals(CallState.Listening, calls.screen.value?.call)
        calls.photoChosen { aPhoto }
        advanceTimeBy(5_000)
        assertEquals(TranscriptLine(Who.User, "", aPhoto), calls.screen.value?.transcript?.get(1))
        calls.hangUp()
    }

    @Test
    fun eachCallStartsByDeletingACameraShotLeftByAKilledProcess() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertEquals(1, leftoverShotsForgotten)
        calls.hangUp()
    }

    @Test
    fun aPhotoPickLeftOpenEndsTheCallAtTheLimit() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.choosingPhoto()
        calls.leave()
        advanceTimeBy(CallViewModel.PHOTO_PICK_LIMIT - 1.seconds)
        assertEquals(CallState.Listening, calls.screen.value?.call)
        advanceTimeBy(2.seconds)
        assertEquals(CallState.Ended, calls.screen.value?.call)
        assertTrue("call ended: the photo pick stayed open past ${CallViewModel.PHOTO_PICK_LIMIT}" in log, "log $log")
    }

    @Test
    fun whileAwayForAPhotoTheMicAndSpeakerPauseAndComeBackWithThePhoto() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.choosingPhoto()
        calls.leave()
        runCurrent()
        assertEquals(AudioMode.ChatOnly, calls.screen.value?.mode)
        assertEquals(AudioMode.ChatOnly, routing.routed.last())
        calls.photoChosen { aPhoto }
        runCurrent()
        assertEquals(AudioMode.Speaker, calls.screen.value?.mode)
        advanceTimeBy(CallViewModel.PHOTO_PICK_LIMIT + 1.seconds)
        assertEquals(CallState.Listening, calls.screen.value?.call)
        calls.hangUp()
    }

    @Test
    fun aCancelledPickAlsoBringsTheVoiceBack() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Earpiece)
        runCurrent()
        calls.choosingPhoto()
        calls.leave()
        calls.photoNotChosen()
        runCurrent()
        assertEquals(AudioMode.Earpiece, calls.screen.value?.mode)
        calls.hangUp()
    }

    @Test
    fun leavingTheScreenAfterAPhotoWasChosenEndsTheCall() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.choosingPhoto()
        calls.photoChosen { aPhoto }
        calls.leave()
        runCurrent()
        assertEquals(CallState.Ended, calls.screen.value?.call)
    }

    @Test
    fun aNewCallForgetsAPhotoPickTheLastCallNeverGotBack() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.choosingPhoto()
        calls.end()
        calls.hangUp()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.leave()
        runCurrent()
        assertEquals(CallState.Ended, calls.screen.value?.call)
    }

    @Test
    fun leavingTheScreenAfterThePhotoCameBackEndsTheCall() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.choosingPhoto()
        calls.photoNotChosen()
        calls.leave()
        runCurrent()
        assertEquals(CallState.Ended, calls.screen.value?.call)
    }

    @Test
    fun leavingTheScreenWithNoPhotoPendingEndsTheCall() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.leave()
        runCurrent()
        assertEquals(CallState.Ended, calls.screen.value?.call)
    }

    @Test
    fun aPhotoThatArrivesAfterTheCallEndedSaysSoAndIsNotLoggedAsSent() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.end()
        runCurrent()
        calls.photoChosen { aPhoto }
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(PhotoTrouble.CallOver, screen.photoTrouble)
        assertEquals(listOf(Who.Otto), screen.transcript.map { it.who })
        assertTrue("photo not sent: the call is over" in log, "log $log")
        assertTrue(log.none { it.startsWith("photo sent") }, "log $log")
    }

    @Test
    fun aPhoneWithNoAppForThePhotoSaysSo() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.ChatOnly)
        runCurrent()
        calls.choosingPhoto()
        calls.photoNotChosen(PhotoTrouble.NoPhotoApp)
        runCurrent()
        assertEquals(PhotoTrouble.NoPhotoApp, calls.screen.value?.photoTrouble)
        assertTrue("photo not chosen: NoPhotoApp" in log, "log $log")
        calls.hangUp()
    }

    @Test
    fun aPhotoThatCannotBeReadIsShownAndLogged() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.ChatOnly)
        runCurrent()
        calls.photoChosen { throw IOException("the picker lost the file") }
        runCurrent()
        assertEquals(PhotoTrouble.Unreadable, calls.screen.value?.photoTrouble)
        assertTrue(log.any { "photo not sent" in it && "the picker lost the file" in it }, "log $log")
        calls.photoChosen { aPhoto }
        runCurrent()
        assertEquals(null, calls.screen.value?.photoTrouble)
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
