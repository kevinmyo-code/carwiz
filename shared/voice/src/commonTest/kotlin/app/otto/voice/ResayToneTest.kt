package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ResayToneTest {
    @Test
    fun aReplySaidAgainAfterAHoldKeepsItsTone() = runTest {
        val (replies, log) = heldAndSaidAgain(ModelEvent.Text("[tone:concerned]One. "), ModelEvent.Text("Two. "), ModelEvent.Text("Three."))
        assertEquals(listOf("One.", "Two.", "Three.", "Two.", "Three."), replies.map { it.first })
        assertTrue(replies.all { it.second == Tone.Concerned }, "$replies")
        assertTrue("tone tone=concerned source=model" in log, "$log")
    }

    @Test
    fun aLaughingReplySaidAgainAfterAHoldDoesNotLaughAgain() = runTest {
        val (replies, _) = heldAndSaidAgain(ModelEvent.Text("[tone:laughing]One. "), ModelEvent.Text("Two. "), ModelEvent.Text("Three."))
        assertEquals(
            listOf("One." to Tone.Laughing, "Two." to Tone.Relaxed, "Three." to Tone.Relaxed, "Two." to Tone.Relaxed, "Three." to Tone.Relaxed),
            replies,
        )
    }

    @Test
    fun aLaughingReplyHeldInItsFirstSentenceDoesNotLaughAgain() = runTest {
        val (replies, _) = heldAndSaidAgain(ModelEvent.Text("[tone:laughing]One. "), ModelEvent.Text("Two. "), ModelEvent.Text("Three."), holdAfterMs = 700)
        assertEquals(
            listOf("One." to Tone.Laughing, "Two." to Tone.Relaxed, "One." to Tone.Relaxed, "Two." to Tone.Relaxed, "Three." to Tone.Relaxed),
            replies,
        )
    }

    @Test
    fun aRelaxedReplyTheGuardDroppedIsSaidAgainAsTheAdvisor() = runTest {
        val (replies, _) = heldAndSaidAgain(ModelEvent.Text("[tone:relaxed]Pull over. "), ModelEvent.Text("Two. "), ModelEvent.Text("Three."))
        assertEquals(listOf("Pull over.", "Two.", "Three.", "Two.", "Three."), replies.map { it.first })
        assertTrue(replies.all { it.second == Tone.Advisor }, "$replies")
    }

    private suspend fun TestScope.heldAndSaidAgain(vararg reply: ModelEvent, holdAfterMs: Long = 1_300): Pair<List<Pair<String, Tone>>, List<String>> {
        val clock = TestClock(testScheduler.timeSource)
        val speaker = FakeSpeaker(clock)
        val textToSpeech = FakeTextToSpeech(clock)
        val model = FakeLanguageModel(clock, listOf(reply.toList()))
        val holds = MutableStateFlow<CallHold>(CallHold.Released)
        val log = mutableListOf<String>()
        val call = OttoCall(
            AudioMode.Speaker,
            CallAudio(Microphone { emptyFlow() }, speaker, FakeAudioRouting(), holds),
            VoiceVendors(FakeSpeechToText(clock), model, textToSpeech, ScriptedVoice(), FakeTurnEndModel(), unusedConsultant, unusedFeedbackBox),
            ClipPicker(FakeClipLibrary(), Random(1)),
            FakeCarTools(snapshot = gtiWithACatalystCode),
            noGuestReads,
            FakeVehicleKnowledge(),
            FakeMemory(),
            CallLog(VoiceLog { log += it }),
            { TimeZone.UTC },
            testScheduler.timeSource,
        )
        val calling = launch { call.run() }
        delay(3_000)
        call.type("Any codes?")
        delay(holdAfterMs)
        holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(1_700)
        holds.value = CallHold.Released
        delay(3_000)
        calling.cancel()
        return textToSpeech.said.drop(1) to log
    }
}
