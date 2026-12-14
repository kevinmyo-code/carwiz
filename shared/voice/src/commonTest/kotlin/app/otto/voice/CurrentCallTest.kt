package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CurrentCallTest {
    private val kept = mutableListOf<PastCall>()

    private fun TestScope.calls(car: CarSnapshot = gtiWithACatalystCode) = CurrentCall(
        scope = backgroundScope,
        newCall = { mode, _ -> chatCall(mode, car) },
        log = VoiceLog {},
        forgetLeftoverShot = {},
        keep = { kept += it },
        now = { today },
    )

    private fun TestScope.chatCall(mode: AudioMode, car: CarSnapshot): OttoCall {
        val clock = TestClock(testScheduler.timeSource)
        return OttoCall(
            mode,
            CallAudio(Microphone { emptyFlow() }, FakeSpeaker(clock), FakeAudioRouting()),
            VoiceVendors(
                speechToText = FakeSpeechToText(clock),
                model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text("You have one code.")))),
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
            VoiceLog {},
            { TimeZone.UTC },
            testScheduler.timeSource,
        )
    }

    @Test
    fun anEndedCallIsKeptWithItsStartItsCarItsLengthAndItsLines() = runTest {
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
