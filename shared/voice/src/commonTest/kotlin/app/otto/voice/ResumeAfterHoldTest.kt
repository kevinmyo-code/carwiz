package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ResumeAfterHoldTest {
    private val threeSentences = listOf(ModelEvent.Text("One. "), ModelEvent.Text("Two. "), ModelEvent.Text("Three."))
    private val okay = listOf(ModelEvent.Text("Okay."))

    private class Parts(
        scope: TestScope,
        rounds: List<List<ModelEvent>>,
        nextTokenMs: Long = 0,
        firstAudioMs: List<Long> = listOf(250),
        feedback: FeedbackBox = unusedFeedbackBox,
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val speaker = FakeSpeaker(clock)
        val textToSpeech = FakeTextToSpeech(clock, firstAudioMs = firstAudioMs)
        val model = FakeLanguageModel(clock, rounds, nextTokenMs = nextTokenMs)
        val holds = MutableStateFlow<CallHold>(CallHold.Released)
        val log = mutableListOf<String>()
        val call = OttoCall(
            AudioMode.Speaker,
            CallAudio(Microphone { emptyFlow() }, speaker, FakeAudioRouting(), holds),
            VoiceVendors(FakeSpeechToText(clock), model, textToSpeech, ScriptedVoice(), FakeTurnEndModel(), unusedConsultant),
            ClipPicker(FakeClipLibrary(), Random(1)),
            FakeCarTools(snapshot = gtiWithACatalystCode),
            noGuestReads,
            FakeVehicleKnowledge(),
            FakeMemory(),
            CallLog(VoiceLog { log += it }),
            { TimeZone.UTC },
            scope.testScheduler.timeSource,
            reports = feedback,
        )
        val repliesSpoken get() = textToSpeech.spoken.drop(1)

        fun hold() {
            holds.value = CallHold.Held(HoldCause.LossTransient)
        }

        fun release() {
            holds.value = CallHold.Released
        }
    }

    @Test
    fun aReplyHeldInItsSecondSentenceIsSaidAgainFromThatSentenceWhenTheHoldEnds() = runTest {
        val parts = Parts(this, listOf(threeSentences, okay))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_300)
        parts.hold()
        delay(1_700)
        assertEquals(listOf("One.", "Two.", "Three."), parts.repliesSpoken)
        parts.release()
        delay(3_000)
        assertEquals(listOf("One.", "Two.", "Three.", "Two.", "Three."), parts.repliesSpoken)
        assertEquals(2, parts.speaker.played.count { it.atMs >= 6_000 })
        assertEquals(1, parts.call.transcript.value.count { it.text == "One. Two. Three." })
        assertTrue("resume_resay chars=${" Two. Three.".length}" in parts.log, "log ${parts.log}")
        parts.call.type("And?")
        delay(2_000)
        calling.cancel()
        assertEquals(ModelMessage.OttoSaid("One. Two. Three."), parts.model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().last())
    }

    @Test
    fun aRoundStillStreamingWhenTheHoldEndsIsSaidOnceAndInOrder() = runTest {
        val parts = Parts(this, listOf(threeSentences), nextTokenMs = 1_000)
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_500)
        parts.hold()
        delay(500)
        parts.release()
        delay(4_000)
        calling.cancel()
        assertEquals(1, parts.repliesSpoken.count { it == "Three." }, "spoken ${parts.repliesSpoken}")
        assertEquals("Three.", parts.repliesSpoken.last())
        assertEquals(1, parts.call.transcript.value.count { it.text == "One. Two. Three." })
    }

    @Test
    fun aSecondHoldDuringTheResayPausesItAndItGoesOnFromTheSentenceNotHeard() = runTest {
        val parts = Parts(this, listOf(threeSentences, okay))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_300)
        parts.hold()
        delay(1_700)
        parts.release()
        delay(1_000)
        parts.hold()
        delay(1_000)
        parts.release()
        delay(3_000)
        assertEquals(listOf("One.", "Two.", "Three.", "Two.", "Three.", "Three."), parts.repliesSpoken)
        assertEquals(1, parts.call.transcript.value.count { it.text == "One. Two. Three." })
        assertEquals(listOf(" Two. Three.".length, " Three.".length), parts.log.filter { it.startsWith("resume_resay chars=") }.map { it.substringAfter("=").toInt() })
        parts.call.type("And?")
        delay(2_000)
        calling.cancel()
        assertEquals(ModelMessage.OttoSaid("One. Two. Three."), parts.model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().last())
    }

    @Test
    fun aResayThatFailsLeavesTheHistoryAtWhatWasHeard() = runTest {
        val parts = Parts(this, listOf(threeSentences, okay), firstAudioMs = listOf(250, 250, 250, 250, 250, 60_000, 250))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_300)
        parts.hold()
        delay(1_700)
        parts.release()
        delay(15_000)
        parts.call.type("And?")
        delay(2_000)
        calling.cancel()
        assertEquals(ModelMessage.OttoSaid("One. Two."), parts.model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().last())
    }

    @Test
    fun aReplyHeldBeforeAnyWordWasHeardIsSaidWholeWhenTheHoldEnds() = runTest {
        val parts = Parts(this, listOf(threeSentences))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(300)
        parts.hold()
        delay(2_000)
        assertEquals(emptyList(), parts.repliesSpoken)
        parts.release()
        delay(3_000)
        calling.cancel()
        assertEquals(listOf("One.", "Two.", "Three."), parts.repliesSpoken)
        assertEquals(1, parts.call.transcript.value.count { it.text == "One. Two. Three." })
    }

    @Test
    fun aTurnRightAfterTheHoldWinsOverTheResay() = runTest {
        val parts = Parts(this, listOf(threeSentences, okay))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_300)
        parts.hold()
        delay(1_700)
        parts.release()
        parts.call.type("Never mind.")
        delay(3_000)
        calling.cancel()
        assertEquals(listOf("One.", "Two.", "Three.", "Okay."), parts.repliesSpoken)
        assertEquals(listOf("One. Two.", "Never mind.", "Okay."), parts.call.transcript.value.drop(3).map { it.text })
    }

    @Test
    fun anAnswerTypedDuringTheHoldIsNotSaidWhenTheHoldEnds() = runTest {
        val parts = Parts(this, listOf(threeSentences))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.hold()
        delay(100)
        parts.call.type("Any codes?")
        delay(3_000)
        parts.release()
        delay(3_000)
        calling.cancel()
        assertEquals(emptyList(), parts.repliesSpoken)
        assertEquals("One. Two. Three.", parts.call.transcript.value.last().text)
    }

    @Test
    fun aHoldLongerThanTheResayLimitDropsTheResayAndTheHistoryKeepsOnlyWhatWasHeard() = runTest {
        val parts = Parts(this, listOf(threeSentences, okay))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_050)
        parts.hold()
        delay(CallCoordinator.RESAY_WITHIN + 1.minutes)
        parts.release()
        delay(3_000)
        assertEquals(listOf("One.", "Two.", "Three."), parts.repliesSpoken)
        assertEquals("One.", parts.call.transcript.value.last().text)
        assertTrue(parts.log.any { it.startsWith("resume_resay dropped held_ms=") }, "log ${parts.log}")
        parts.call.type("And?")
        delay(2_000)
        calling.cancel()
        assertEquals(ModelMessage.OttoSaid("One."), parts.model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().last())
    }

    @Test
    fun aTurnCutBeforeTheModelSawItKeepsTheReplyBeforeIt() = runTest {
        val parts = Parts(this, listOf(threeSentences, okay))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(5_000)
        parts.call.type("And?")
        parts.call.type("Also the oil?")
        delay(3_000)
        calling.cancel()
        assertTrue(ModelMessage.OttoSaid("One. Two. Three.") in parts.model.asked.last().conversation, "history ${parts.model.asked.last().conversation}")
    }

    @Test
    fun aResayOfAReplyEndingInALineBreakGivesTheHistoryTheWholeReply() = runTest {
        val endsInABreak = listOf(ModelEvent.Text("One. "), ModelEvent.Text("Two. "), ModelEvent.Text("Three.\n"))
        val parts = Parts(this, listOf(endsInABreak, okay))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_300)
        parts.hold()
        delay(1_700)
        parts.release()
        delay(3_000)
        parts.call.type("And?")
        delay(2_000)
        calling.cancel()
        assertEquals(ModelMessage.OttoSaid("One. Two. Three.\n"), parts.model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().last())
    }

    @Test
    fun aHoldLongerThanTheResayLimitVoidsAReadBackTheUserNeverHeard() = runTest {
        val box = FakeFeedbackBox()
        val readBack = listOf(ModelEvent.ToolCall(OttoTool.SendFeedback.toolName, mapOf("type" to "suggestion", "summary" to "the app should show your fuel economy")))
        val parts = Parts(this, listOf(readBack, okay), feedback = box)
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("I have a suggestion: the app should show my fuel economy.")
        delay(1_050)
        parts.hold()
        delay(CallCoordinator.RESAY_WITHIN + 1.minutes)
        parts.release()
        delay(3_000)
        parts.call.type("Yes.")
        delay(3_000)
        calling.cancel()
        assertEquals(emptyList(), box.sent)
        assertTrue("feedback talked_over" in parts.log, "log ${parts.log}")
    }
}
