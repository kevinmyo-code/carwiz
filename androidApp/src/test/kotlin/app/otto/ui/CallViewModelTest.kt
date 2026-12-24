package app.otto.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.otto.cartools.BluetoothAccess
import app.otto.cartools.BluetoothRequest
import app.otto.model.CarDetails
import app.otto.voice.AccountStop
import app.otto.voice.AdapterSetup
import app.otto.voice.AudioMode
import app.otto.voice.AudioWindow
import app.otto.voice.CallAsk
import app.otto.voice.CallAudio
import app.otto.voice.CallCar
import app.otto.voice.CallHold
import app.otto.voice.CallLog
import app.otto.voice.CallState
import app.otto.voice.CarCode
import app.otto.voice.CurrentCall
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.HoldCause
import app.otto.voice.Microphone
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.SetupResult
import app.otto.voice.SetupRetry
import app.otto.voice.SetupStop
import app.otto.voice.SetupTrigger
import app.otto.voice.Speaker
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voicetest.scannedWithNothingMissing
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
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
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class CallViewModelTest {
    private val main = StandardTestDispatcher()
    private val speaker = RecordingSpeaker()
    private val routing = RecordingRouting()
    private val holds = MutableStateFlow<CallHold>(CallHold.Released)
    private val bluetooth = MutableStateFlow(false)
    private val log = mutableListOf<String>()
    private val gti = scannedWithNothingMissing("GTI", Instant.parse("2026-12-11T08:00:00Z"), Instant.parse("2026-12-11T09:30:00Z"), listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1")))

    private val aPhoto = Photo(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()), PhotoType.Jpeg)

    private var leftoverShotsForgotten = 0
    private val startedOn = mutableListOf<CallCar>()

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private lateinit var current: CurrentCall

    private fun TestScope.viewModel(
        microphone: Flow<AudioWindow> = emptyFlow(),
        speaker: Speaker = this@CallViewModelTest.speaker,
        setup: SetupRetry = SetupRetry(NoAdapterSetup),
        vendors: VoiceVendors = fakeVendors(),
        clipsReady: suspend () -> Unit = {},
    ): CallViewModel {
        if (!::current.isInitialized) current = currentCall(microphone, speaker, vendors)
        return CallViewModel(current, BluetoothRequest(), setup, VoiceLog { log += it }, clipsReady)
    }

    private fun TestScope.currentCall(microphone: Flow<AudioWindow>, speaker: Speaker, vendors: VoiceVendors) = CurrentCall(
        scope = backgroundScope,
        newCall = { mode, car ->
            startedOn += car
            OttoCall(
                mode,
                CallAudio(Microphone { microphone }, speaker, routing, holds, bluetooth),
                vendors,
                oneClipEach(),
                carTools(gti),
                noGuestReads,
                NoKnowledge,
                rememberNothing,
                CallLog(VoiceLog { log += it }),
                { TimeZone.UTC },
                testScheduler.timeSource,
            )
        },
        log = VoiceLog { log += it },
        forgetLeftoverShot = { leftoverShotsForgotten++ },
        keep = {},
        now = { Instant.DISTANT_PAST },
    )

    @Test
    fun aCallStartedWhileTheClipsStillDecodeBeginsOnceTheyAreReady() = runTest(main) {
        val decoded = CompletableDeferred<Unit>()
        val calls = viewModel(clipsReady = decoded::await)
        calls.start(AudioMode.ChatOnly)
        assertNull(current.call.value)
        decoded.complete(Unit)
        runCurrent()
        assertTrue(current.onACall)
        calls.hangUp()
    }

    @Test
    fun hangingUpWhileTheClipsStillDecodeStartsNoCall() = runTest(main) {
        val decoded = CompletableDeferred<Unit>()
        val calls = viewModel(clipsReady = decoded::await)
        calls.start(AudioMode.ChatOnly)
        calls.hangUp()
        decoded.complete(Unit)
        runCurrent()
        assertNull(current.call.value)
    }

    @Test
    fun allowingThePermissionOwesTheNextTurnAConnectEvenWhenTheStopDidNot() = runTest(main) {
        val stillMissing = object : AdapterSetup {
            override suspend fun connect(): SetupResult = SetupResult.Stopped(SetupStop.PermissionMissing)
        }
        val setup = SetupRetry(stillMissing)
        setup.connect()
        setup.owed(SetupTrigger.UserTurn)
        assertFalse(setup.due(SetupTrigger.UserTurn))
        viewModel(setup = setup).bluetoothAnswered(BluetoothAccess.Allowed)
        assertTrue(setup.due(SetupTrigger.UserTurn))
    }

    @Test
    fun theCarAskedForBeforeThePermissionPromptIsTheCarTheCallStartsOnAfterIt() = runTest(main) {
        val guest = CallCar.Guest(GuestCar(CarDetails.None, GuestReason.Friend))
        val calls = viewModel()
        calls.askedToCall(guest, null)
        calls.startAskedCall(AudioMode.ChatOnly)
        runCurrent()
        assertEquals(listOf<CallCar>(guest), startedOn)
        calls.hangUp()
    }

    @Test
    fun theAskGivenBeforeThePermissionPromptIsTheFirstTurnOfTheCallAfterIt() = runTest(main) {
        val calls = viewModel()
        calls.askedToCall(CallCar.Garage, CallAsk.findCause(listOf("P0420")))
        calls.startAskedCall(AudioMode.ChatOnly)
        advanceTimeBy(5_000)
        assertEquals(
            listOf(Who.User to "Help me find the cause of P0420.", Who.Otto to "The GTI has P0420."),
            checkNotNull(calls.screen.value).transcript.map { it.who to it.text },
        )
        calls.hangUp()
    }

    @Test
    fun startingACallShowsOttoPickingUpOnTheSpeaker() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(CallState.Listening, screen.call)
        assertEquals(AudioMode.Speaker, screen.mode)
        assertEquals(listOf("ring_1", "pickup_1"), speaker.clips.map { it.id })
        assertEquals(TranscriptLine(Who.Otto, speaker.clips.last().words), screen.transcript.first())
        assertEquals(listOf(Who.Otto to true), screen.transcript.drop(1).map { it.who to ("GTI" in it.text) })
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
            screen.transcript.drop(2).map { it.who to it.text },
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
        assertEquals(TranscriptLine(Who.User, "", aPhoto), screen.transcript[2])
        assertEquals("The GTI has P0420.", screen.transcript[3].text)
        assertTrue("photo sent: image/jpeg photo of 4 bytes" in log, "log $log")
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
    fun theCallKeepsRunningAfterTheScreenGoesAway() = runTest(main) {
        val first = viewModel()
        val screens = ViewModelStore()
        ViewModelProvider.create(screens, viewModelFactory { initializer { first } })[CallViewModel::class]
        first.start(AudioMode.Speaker)
        runCurrent()
        screens.clear()
        advanceTimeBy(10.minutes)
        assertEquals(CallState.Listening, current.call.value?.state?.value)
        assertEquals(AudioMode.Speaker, current.call.value?.mode?.value)
        val back = viewModel()
        runCurrent()
        assertEquals(CallState.Listening, back.screen.value?.call)
        assertEquals(listOf(Who.Otto, Who.Otto), back.screen.value?.transcript?.map { it.who })
        back.hangUp()
    }

    @Test
    fun aRecreatedScreenCountsTheCallFromItsStart() = runTest(main) {
        viewModel().start(AudioMode.Speaker)
        runCurrent()
        advanceTimeBy(10.minutes)
        val back = viewModel()
        runCurrent()
        assertEquals(10.minutes, back.screen.value?.length?.invoke())
        back.hangUp()
    }

    @Test
    fun aPhotoChosenAfterALongTimeAwayStillReachesOtto() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        advanceTimeBy(10.minutes)
        calls.photoChosen { aPhoto }
        advanceTimeBy(5_000)
        assertEquals(TranscriptLine(Who.User, "", aPhoto, at = 10.minutes), calls.screen.value?.transcript?.get(2))
        assertEquals(AudioMode.Speaker, calls.screen.value?.mode)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker), routing.routed)
        calls.hangUp()
    }

    @Test
    fun aCallEndedFromOutsideTheScreenShowsAsEnded() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        current.end()
        runCurrent()
        assertEquals(CallState.Ended, calls.screen.value?.call)
        assertTrue("call ended" in log, "log $log")
        assertEquals(null, routing.routed.last())
    }

    @Test
    fun aNewCallShowsTheCallScreen() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        assertTrue(calls.shown.value)
        calls.hangUp()
    }

    @Test
    fun hidingTheCallScreenKeepsTheCallRunning() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.hide()
        advanceTimeBy(10.minutes)
        assertFalse(calls.shown.value)
        assertEquals(CallState.Listening, calls.screen.value?.call)
        calls.showLiveCall()
        assertTrue(calls.shown.value)
        calls.hangUp()
    }

    @Test
    fun aCallEndedWhileHiddenMakesWayForTheNextCall() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.hide()
        current.end()
        runCurrent()
        calls.start(AudioMode.Handset)
        runCurrent()
        assertEquals(CallState.Listening, calls.screen.value?.call)
        assertEquals(AudioMode.Handset, calls.screen.value?.mode)
        assertTrue(calls.shown.value)
        calls.hangUp()
    }

    @Test
    fun aPhotoThatArrivesAfterTheCallEndedSaysSoAndIsNotLoggedAsSent() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        current.end()
        runCurrent()
        calls.photoChosen { aPhoto }
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(PhotoTrouble.CallOver, screen.photoTrouble)
        assertEquals(listOf(Who.Otto, Who.Otto), screen.transcript.map { it.who })
        assertTrue("photo not sent: the call is over" in log, "log $log")
        assertTrue(log.none { it.startsWith("photo sent") }, "log $log")
    }

    @Test
    fun aPhoneWithNoAppForThePhotoSaysSo() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.ChatOnly)
        runCurrent()
        calls.photoFailed(PhotoTrouble.NoPhotoApp)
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
    fun theScreenShowsWhyTheCallIsHeldUntilItIsReleased() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        holds.value = CallHold.Held(HoldCause.Loss)
        runCurrent()
        assertEquals(HoldCause.Loss, calls.screen.value?.hold)
        holds.value = CallHold.Released
        runCurrent()
        assertNull(calls.screen.value?.hold)
        calls.hangUp()
    }

    @Test
    fun switchingTheAudioModeShowsAndRoutesIt() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.switchTo(AudioMode.Handset)
        runCurrent()
        assertEquals(AudioMode.Handset, calls.screen.value?.mode)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker, AudioMode.Handset), routing.routed)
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
        current.end()
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(CallState.Ended, screen.call)
        assertEquals(listOf(Who.Otto, Who.Otto), screen.transcript.map { it.who })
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
    fun aModelWhoseAccountCannotServeEndsTheCallAndTheScreenSaysWhich() = runTest(main) {
        val calls = viewModel(vendors = fakeVendors(model = RefusedAccount(AccountStop.BedrockQuota)))
        calls.start(AudioMode.ChatOnly)
        runCurrent()
        assertNull(calls.screen.value?.stop)
        calls.type("Any codes?")
        advanceTimeBy(5_000)
        val screen = checkNotNull(calls.screen.value)
        assertEquals(CallState.Ended, screen.call)
        assertEquals(AccountStop.BedrockQuota, screen.stop)
        assertTrue("call_stopped account=bedrock reason=quota" in log, "log $log")
        assertEquals("CannotTalk clip", screen.transcript.last().text)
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

    @Test
    fun mutingShowsOnTheScreenAndIsLogged() = runTest(main) {
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        calls.mute(true)
        runCurrent()
        assertTrue(checkNotNull(calls.screen.value).muted)
        calls.mute(false)
        runCurrent()
        assertFalse(checkNotNull(calls.screen.value).muted)
        assertEquals(listOf("mute_on", "mute_off"), log.filter { it.startsWith("mute_") })
        calls.hangUp()
    }

    @Test
    fun aCallStartedInTheCarGoesToTheCarAndChatOnlyKnowsTheWayBack() = runTest(main) {
        bluetooth.value = true
        val calls = viewModel()
        calls.start(AudioMode.Speaker)
        runCurrent()
        val screen = checkNotNull(calls.screen.value)
        assertEquals(AudioMode.Handset, screen.mode)
        assertEquals(AudioMode.Handset, screen.voiceMode)
        assertEquals(listOf<AudioMode?>(AudioMode.Handset), routing.routed)
        calls.hangUp()
    }
}
