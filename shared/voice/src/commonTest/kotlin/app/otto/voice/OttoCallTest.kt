package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class OttoCallTest {
    private class Parts(
        scope: TestScope,
        first: AudioMode,
        clips: ClipPicker = ClipPicker(FakeClipLibrary(), Random(1)),
        car: CarSnapshot = gtiWithACatalystCode,
        tools: CarTools = FakeCarTools(snapshot = car),
        val knowledge: FakeVehicleKnowledge = FakeVehicleKnowledge(),
        rounds: List<List<ModelEvent>> = listOf(listOf(ModelEvent.Text("You have one code, "), ModelEvent.Text("P0420."))),
        val routing: FakeAudioRouting = FakeAudioRouting(),
        val holds: MutableStateFlow<CallHold> = MutableStateFlow(CallHold.Released),
        microphone: Microphone = Microphone { emptyFlow() },
        val bluetooth: MutableStateFlow<Boolean> = MutableStateFlow(false),
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val speaker = FakeSpeaker(clock)
        val textToSpeech = FakeTextToSpeech(clock)
        val model = FakeLanguageModel(clock, rounds)
        val log = mutableListOf<String>()
        val call = OttoCall(
            first,
            CallAudio(microphone, speaker, routing, holds, bluetooth),
            VoiceVendors(
                speechToText = FakeSpeechToText(clock),
                model = model,
                textToSpeech = textToSpeech,
                voiceActivity = ScriptedVoice(),
                turnEndModel = FakeTurnEndModel(),
                consultant = unusedConsultant,
            ),
            clips,
            tools,
            knowledge,
            FakeMemory(),
            VoiceLog { log += it },
            scope.testScheduler.timeSource,
        )
    }

    @Test
    fun aChatOnlyCallAnswersATypedQuestionFromTheCarInTextAlone() = runTest {
        val parts = Parts(this, AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("Any codes?")
        delay(2_000)
        calling.cancel()
        val lines = parts.call.transcript.value
        assertEquals(listOf(Who.Otto, Who.Otto, Who.User, Who.Otto), lines.map { it.who })
        assertTrue("GTI" in lines[1].text, "followed the pickup with ${lines[1].text}")
        assertEquals(listOf("Any codes?", "You have one code, P0420."), lines.drop(2).map { it.text })
        assertEquals(listOf(gtiWithACatalystCode), parts.model.asked.map { it.car })
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played)
    }

    @Test
    fun aCallLooksTheCarUpOnceAtTheStartAndTheToolAnswersFromThatLookup() = runTest {
        val parts = Parts(
            this,
            AudioMode.ChatOnly,
            tools = LiveCarTools(FakeCarReadings(), m3Car),
            knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = 1_500),
            rounds = listOf(listOf(ModelEvent.ToolCall("look_up_known_issues", emptyMap())), listOf(ModelEvent.Text("BMW recalled the driver's air bag."))),
        )
        val calling = launch { parts.call.run() }
        delay(2_000)
        parts.call.type("Any recalls?")
        delay(2_000)
        calling.cancel()
        assertEquals(listOf(m3), parts.knowledge.asked)
        val answered = parts.model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().single()
        assertTrue("Campaign 20V017000" in answered.result, answered.result)
    }

    @Test
    fun hangingUpNeverWaitsForALookupThatIgnoresCancellation() = runTest {
        val parts = Parts(
            this,
            AudioMode.Speaker,
            tools = LiveCarTools(FakeCarReadings(), m3Car),
            knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = 40_000, ignoresCancellation = true),
        )
        var endedAtMs: Long? = null
        val calling = launch {
            try {
                parts.call.run()
            } finally {
                endedAtMs = testScheduler.currentTime
            }
        }
        delay(1_000)
        calling.cancel()
        runCurrent()
        assertEquals(1_000L, endedAtMs)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
        assertEquals(1.seconds, parts.call.length())
    }

    @Test
    fun aPhotoInAVoiceCallReachesTheModelWithTheCarAndShowsInTheTranscript() = runTest {
        val parts = Parts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.show(aCoolantLeak)
        delay(2_000)
        calling.cancel()
        val asked = parts.model.asked.single()
        assertEquals(gtiWithACatalystCode, asked.car)
        val followUp = parts.call.transcript.value[1].text
        assertEquals(listOf(ModelMessage.OttoSaid(followUp), ModelMessage.UserShowed(aCoolantLeak)), asked.conversation)
        assertEquals(TranscriptLine(Who.User, "", aCoolantLeak), parts.call.transcript.value.untimed()[2])
        assertEquals(listOf(followUp, "You have one code, P0420."), parts.textToSpeech.spoken)
    }

    @Test
    fun theCallRoutesItsAudioAtTheStartFollowsTheModeAndReleasesItAtTheEnd() = runTest {
        val parts = Parts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.switchTo(AudioMode.Handset)
        delay(100)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Speaker, AudioMode.Handset, null), parts.routing.routed)
        assertEquals(AudioMode.Handset, parts.call.mode.value)
        assertEquals(CallState.Ended, parts.call.state.value)
        assertEquals(listOf("ring", "pickup"), parts.speaker.played.map { it.what.substringBefore('_') })
        assertEquals(listOf("pickup after_call_start_ms=0", "greeting_heard after_call_start_ms=800"), parts.log)
    }

    @Test
    fun aRouteThatThrowsAtTheStartStillReleasesTheAudio() = runTest {
        val parts = Parts(this, AudioMode.Speaker, routing = FakeAudioRouting(broken = setOf(AudioMode.Speaker)))
        val failure = assertFailsWith<IllegalStateException> { parts.call.run() }
        assertEquals("route Speaker failed", failure.message)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
    }

    @Test
    fun aPhoneCallHoldsOttoUntilItEndsAndTheScreenSeesTheHold() = runTest {
        val parts = Parts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(1)
        assertEquals(HoldCause.LossTransient, parts.call.onHold.value)
        assertFalse(parts.speaker.playing)
        parts.holds.value = CallHold.Released
        delay(1)
        assertNull(parts.call.onHold.value)
        parts.holds.value = CallHold.Held(HoldCause.Loss)
        delay(1)
        calling.cancel()
        calling.join()
        assertEquals(
            listOf("hold_start reason=loss_transient", "hold_end reason=gain", "hold_start reason=loss", "hold_end reason=call_end"),
            parts.log.filter { it.startsWith("hold_") },
        )
    }

    @Test
    fun aTypedQuestionWhileHeldGetsATextAnswerAndNothingIsSpoken() = runTest {
        val parts = Parts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(100)
        val spokenBefore = parts.textToSpeech.spoken.toList()
        parts.call.type("Any codes?")
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals("You have one code, P0420.", parts.call.transcript.value.last().text)
        assertEquals(spokenBefore, parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played.filter { it.atMs >= 100 })
    }

    @Test
    fun aPhotoSentWhileHeldGetsATextAnswerAndNothingIsSpoken() = runTest {
        val parts = Parts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(100)
        val spokenBefore = parts.textToSpeech.spoken.toList()
        parts.call.show(aCoolantLeak)
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals("You have one code, P0420.", parts.call.transcript.value.last().text)
        assertEquals(spokenBefore, parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played.filter { it.atMs >= 100 })
    }

    @Test
    fun aLastingLossAfterATransientOneNeverCutsAnAnswerGivenDuringTheHold() = runTest {
        val parts = Parts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(100)
        parts.call.type("Any codes?")
        delay(1)
        parts.holds.value = CallHold.Held(HoldCause.Loss)
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals("You have one code, P0420.", parts.call.transcript.value.last().text)
        assertEquals(HoldCause.Loss, parts.call.onHold.value)
    }

    @Test
    fun aCallStartedHeldNeverRingsAndSaysNothingUntilReleased() = runTest {
        val parts = Parts(this, AudioMode.Speaker, holds = MutableStateFlow(CallHold.Held(HoldCause.Refused)))
        val calling = launch { parts.call.run() }
        delay(2_000)
        assertEquals(emptyList(), parts.speaker.played)
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        calling.cancel()
        calling.join()
        assertEquals(listOf("hold_start reason=refused", "hold_end reason=call_end"), parts.log.filter { it.startsWith("hold_") })
    }

    @Test
    fun aHoldDuringTheGreetingStopsItAndOttoStaysQuiet() = runTest {
        val parts = Parts(this, AudioMode.Speaker, ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1)))
        val calling = launch { parts.call.run() }
        delay(260)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(3_000)
        calling.cancel()
        calling.join()
        assertEquals(emptyList(), parts.speaker.played.filter { it.atMs >= 260 })
        assertEquals(CallState.Ended, parts.call.state.value)
        assertTrue(parts.call.transcript.value.size <= 1, "transcript ${parts.call.transcript.value}")
    }

    @Test
    fun theCallLengthCountsFromTheStartAndStopsWhenTheCallEnds() = runTest {
        val parts = Parts(this, AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(90.seconds)
        assertEquals(90.seconds, parts.call.length())
        calling.cancel()
        calling.join()
        delay(1.minutes)
        assertEquals(90.seconds, parts.call.length())
    }

    @Test
    fun backToBackCallsNeverPickUpWithTheSameClip() = runTest {
        val clips = ClipPicker(FakeClipLibrary(), Random(1))
        val pickups = List(20) {
            val parts = Parts(this, AudioMode.Speaker, clips)
            val calling = launch { parts.call.run() }
            delay(100)
            calling.cancel()
            calling.join()
            parts.speaker.played.first { it.what.startsWith("pickup") }.what
        }
        assertEquals(emptyList(), pickups.zipWithNext().filter { (a, b) -> a == b })
    }

    @Test
    fun withNoRecordedPickupTheCallLogsThePickupWhenTheSpokenGreetingStarts() = runTest {
        val parts = Parts(this, AudioMode.Speaker, ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1)))
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.cancel()
        assertEquals(listOf("pickup after_call_start_ms=250", "greeting_heard after_call_start_ms=800"), parts.log)
        assertEquals(parts.call.transcript.value.map { it.text }, parts.textToSpeech.spoken)
    }

    @Test
    fun aChatOnlyCallNeverRings() = runTest {
        val noRecordings = ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup - ClipKind.Ring), Random(1))
        val parts = Parts(this, AudioMode.ChatOnly, noRecordings)
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.cancel()
        assertEquals(emptyList(), parts.speaker.played)
        assertEquals(listOf(Who.Otto, Who.Otto), parts.call.transcript.value.map { it.who })
    }

    @Test
    fun aChatOnlyCallShowsTheGreetingAndTheFirstQuestionAsText() = runTest {
        val unrecorded = ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1))
        val parts = Parts(this, AudioMode.ChatOnly, unrecorded, car = CarSnapshot.NoCar)
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.cancel()
        assertEquals(listOf(Who.Otto, Who.Otto), parts.call.transcript.value.map { it.who })
        assertEquals("Let's set up your car. What do you drive?", parts.call.transcript.value.last().text)
        assertEquals(emptyList(), parts.textToSpeech.spoken)
    }

    @Test
    fun aMutedCallHearsNoTurnAndOttoStillSpeaksHisAnswerToATypedMessage() = runTest {
        val parts = Parts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)))
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.mute(true)
        delay(9_000)
        assertEquals(emptyList(), parts.model.asked)
        parts.call.type("Any codes?")
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals(listOf("Any codes?", "You have one code, P0420."), parts.call.transcript.value.drop(2).map { it.text })
        assertEquals("You have one code, P0420.", parts.textToSpeech.spoken.last())
        assertEquals(listOf("mute_on"), parts.log.filter { it.startsWith("mute_") })
    }

    @Test
    fun unmutingLetsOttoHearTheUserAgain() = runTest {
        val parts = Parts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)))
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.mute(true)
        delay(400)
        parts.call.mute(false)
        delay(12_000)
        calling.cancel()
        calling.join()
        assertEquals(1, parts.model.asked.size)
        assertEquals(TranscriptLine(Who.User, "Any codes on my car?"), parts.call.transcript.value.untimed()[2])
        assertEquals(listOf("mute_on", "mute_off"), parts.log.filter { it.startsWith("mute_") })
    }

    @Test
    fun aCarConnectedAtTheStartTakesTheCallAndOneThatDropsHandsItToTheSpeaker() = runTest {
        val parts = Parts(this, AudioMode.Speaker, bluetooth = MutableStateFlow(true))
        val calling = launch { parts.call.run() }
        delay(100)
        assertEquals(AudioMode.Handset, parts.call.mode.value)
        parts.bluetooth.value = false
        delay(1)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Handset, AudioMode.Speaker, null), parts.routing.routed)
        assertEquals(AudioMode.Speaker, parts.call.voiceMode.value)
    }

    @Test
    fun mutingRightAfterAQuestionStillGetsItAnswered() = runTest {
        val parts = Parts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)))
        val calling = launch { parts.call.run() }
        delay(5_174)
        parts.call.mute(true)
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals(1, parts.model.asked.size)
        assertEquals(TranscriptLine(Who.User, "Any codes on my car?"), parts.call.transcript.value.untimed()[2])
        assertEquals("You have one code, P0420.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun typingWhileMutedMidQuestionAndThenUnmutingNeverStartsASecondReply() = runTest {
        val parts = Parts(
            this,
            AudioMode.Speaker,
            rounds = listOf(listOf(ModelEvent.Text("You have one code, P0420."))),
            microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)),
        )
        val calling = launch { parts.call.run() }
        delay(4_500)
        parts.call.mute(true)
        delay(1_500)
        parts.call.type("Any codes?")
        delay(100)
        parts.call.mute(false)
        delay(3_000)
        calling.cancel()
        calling.join()
        val lines = parts.call.transcript.value.drop(2)
        assertEquals(listOf("Any codes on my car?", "Any codes?"), lines.filter { it.who == Who.User }.map { it.text })
        assertEquals(Who.Otto, lines.last().who)
        assertEquals(2, parts.model.asked.size)
    }
}
