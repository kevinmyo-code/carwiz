package app.otto.voice

import app.otto.model.TemperatureUnit
import app.otto.voice.TranscriptLine.Who
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CurrentCallTest {
    private val kept = mutableListOf<PastCall>()

    private var helpImprove = false

    private var clock = today

    private fun TestScope.calls(car: CarSnapshot = gtiWithACatalystCode, replies: List<List<ModelEvent>> = listOf(listOf(ModelEvent.Text("You have one code.")))) = CurrentCall(
        scope = backgroundScope,
        newCall = { mode, _ -> chatCall(mode, car, replies) },
        log = VoiceLog {},
        forgetLeftoverShot = {},
        keep = { kept += it },
        now = { clock },
        training = { helpImprove },
        appVersion = "0.9.0",
    )

    private fun TestScope.chatCall(mode: AudioMode, car: CarSnapshot, replies: List<List<ModelEvent>>): OttoCall {
        val clock = TestClock(testScheduler.timeSource)
        return OttoCall(
            mode,
            CallAudio(Microphone { emptyFlow() }, FakeSpeaker(clock), FakeAudioRouting()),
            VoiceVendors(
                speechToText = FakeSpeechToText(clock),
                model = FakeLanguageModel(clock, replies),
                textToSpeech = FakeTextToSpeech(clock),
                voiceActivity = ScriptedVoice(),
                turnEndModel = FakeTurnEndModel(),
                consultant = unusedConsultant,
                feedback = unusedFeedbackBox,
            ),
            ClipPicker(FakeClipLibrary(), Random(1)),
            FakeCarTools(snapshot = car),
            noGuestReads,
            FakeVehicleKnowledge(),
            FakeMemory(),
            CallLog(VoiceLog {}),
            { TimeZone.UTC },
            testScheduler.timeSource,
        )
    }

    @Test
    fun noCallAndAnEndedCallSpeakNoAlert() = runTest {
        val heat = RaisedAlert(CarAlert.HotEngine(117, 115, TemperatureUnit.Celsius)) {}
        val calls = calls()
        assertEquals(AlertInCall.NotSpoken, calls.alerted(heat))
        calls.start(AudioMode.Speaker)
        delay(1_000)
        assertEquals(AlertInCall.Spoken, calls.alerted(heat))
        calls.end()
        delay(1)
        assertEquals(AlertInCall.NotSpoken, calls.alerted(heat))
    }

    @Test
    fun anAlertRightAfterTheCallStartsIsSpoken() = runTest {
        val calls = calls(replies = listOf(listOf(ModelEvent.Text("Your engine's running hot."))))
        calls.start(AudioMode.Speaker)
        assertEquals(AlertInCall.Spoken, calls.alerted(RaisedAlert(CarAlert.HotEngine(117, 115, TemperatureUnit.Celsius)) {}))
        delay(10_000)
        val lines = checkNotNull(calls.call.value).transcript.value
        assertTrue(lines.any { it.who == Who.Otto && it.text == "Your engine's running hot." }, "lines $lines")
        assertTrue(lines.none { it.who == Who.User }, "lines $lines")
        calls.end()
    }

    @Test
    fun aHugeTypedMessageReachesTheCallCutAtTheCap() = runTest {
        val calls = calls()
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.call.value?.type("a".repeat(TypedMessage.MAX_CHARS * 3))
        delay(1_000)
        val typed = checkNotNull(calls.call.value).transcript.value.single { it.who == Who.User }
        assertEquals(TypedMessage.MAX_CHARS, typed.text.length)
        calls.end()
    }

    @Test
    fun aCallStartsAtATimeThatItsFileKeepsWhole() = runTest {
        clock = today + 123_456_789.nanoseconds
        val calls = calls()
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.end()
        delay(1)
        assertEquals(today + 123.milliseconds, kept.single().started)
    }

    @Test
    fun anEndedCallIsKeptWithItsStartItsCarItsLengthItsLinesAndTheVersionThatTookIt() = runTest {
        val calls = calls()
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.call.value?.type("Any codes?")
        delay(29_000)
        calls.end()
        delay(1)
        val call = kept.single()
        assertEquals(today, call.started)
        assertEquals("GTI", call.car)
        assertEquals(30.seconds, call.length)
        assertEquals(listOf(Who.Otto, Who.Otto, Who.User, Who.Otto), call.lines.map { it.who })
        assertEquals("Any codes?", call.gist)
        assertEquals("0.9.0", call.appVersion)
    }

    @Test
    fun aCallHungUpByVoiceIsKeptOnceWithItsGoodbye() = runTest {
        val calls = calls(replies = listOf(listOf(ModelEvent.ToolCall("control_app", mapOf("action" to "hang_up")))))
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.call.value?.type("Hang up.")
        delay(10_000)
        assertEquals(CallState.Ended, calls.call.value?.state?.value)
        calls.close()
        delay(1)
        assertEquals(listOf("Hang up.", "Okay, bye for now."), kept.single().lines.takeLast(2).map { (it as PastLine.Said).text })
    }

    @Test
    fun aCallThatShowedACardStillKeepsEveryLineOfItsTranscript() = runTest {
        val calls = calls(replies = listOf(listOf(ModelEvent.Text("You have P0420. It's the catalyst."))))
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.call.value?.type("Why is my check engine light on?")
        delay(29_000)
        assertEquals(listOf("P0420"), calls.call.value?.deck?.value?.cards?.map { it.subject })
        calls.end()
        delay(1)
        val call = kept.single()
        assertEquals(listOf(Who.User, Who.Otto), call.lines.takeLast(2).map { it.who })
        assertEquals("You have P0420. It's the catalyst.", (call.lines.last() as PastLine.Said).text)
    }

    @Test
    fun aCallMadeWithHelpImproveOnIsDueForTrainingAndOneMadeWithItOffIsWithheld() = runTest {
        listOf(true, false).forEach { on ->
            helpImprove = on
            val calls = calls()
            calls.start(AudioMode.ChatOnly)
            delay(1_000)
            calls.end()
            delay(1)
        }
        assertEquals(listOf(TrainingCopy.Due, TrainingCopy.Withheld), kept.map { it.training })
    }

    @Test
    fun aCallIsWithheldWhenHelpImproveIsTurnedOffDuringIt() = runTest {
        helpImprove = true
        val calls = calls()
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        helpImprove = false
        calls.end()
        delay(1)
        assertEquals(TrainingCopy.Withheld, kept.single().training)
    }

    @Test
    fun aKeptCallNamesEachToolThatRanOnce() = runTest {
        val lookUp = listOf(ModelEvent.ToolCall("look_up_known_issues", emptyMap()))
        val calls = calls(replies = listOf(lookUp, lookUp, listOf(ModelEvent.Text("Nothing known."))))
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.call.value?.type("Anything known about my car?")
        delay(29_000)
        calls.end()
        delay(1)
        assertEquals(listOf("look_up_known_issues"), kept.single().tools)
    }

    @Test
    fun aCallStartedWithAnAskSkipsTheGreetingAndAnswersTheAskFirst() = runTest {
        val calls = calls(replies = listOf(listOf(ModelEvent.Text("Let's start with the rear oxygen sensor."))))
        calls.start(AudioMode.Speaker, ask = CallAsk.findCause(listOf("P0420")))
        delay(10_000)
        val lines = checkNotNull(calls.call.value).transcript.value
        assertEquals(
            listOf(Who.User to "Help me find the cause of P0420.", Who.Otto to "Let's start with the rear oxygen sensor."),
            lines.map { it.who to it.text },
        )
        calls.end()
        delay(1)
        assertEquals("Help me find the cause of P0420.", kept.single().gist)
    }

    @Test
    fun aCallWithNoCarIsKeptWithNoCar() = runTest {
        val calls = calls(car = CarSnapshot.NoCar)
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.close()
        delay(1)
        assertEquals(null, kept.single().car)
    }

    @Test
    fun aCallIsKeptOnceEvenWhenItIsEndedAndThenClosed() = runTest {
        val calls = calls()
        calls.start(AudioMode.ChatOnly)
        delay(1_000)
        calls.end()
        delay(1)
        calls.close()
        delay(1)
        assertEquals(1, kept.size)
    }
}
