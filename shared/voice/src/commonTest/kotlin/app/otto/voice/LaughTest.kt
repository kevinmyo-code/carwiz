package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class LaughTest {
    private val dropped = "tone_guard from=laughing to=relaxed"
    private val readFreezeFrame = ModelEvent.ToolCall("read_freeze_frame", emptyMap())

    private class Call(scope: TestScope, rounds: List<List<ModelEvent>>, toolMs: Long = 0) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val textToSpeech = FakeTextToSpeech(clock)
        val model = FakeLanguageModel(clock, rounds)
        val log = mutableListOf<String>()
        val said get() = textToSpeech.said.drop(1)
        val call = OttoCall(
            AudioMode.Speaker,
            CallAudio(Microphone { emptyFlow() }, FakeSpeaker(clock), FakeAudioRouting(), MutableStateFlow(CallHold.Released)),
            VoiceVendors(FakeSpeechToText(clock), model, textToSpeech, ScriptedVoice(), FakeTurnEndModel(), unusedConsultant, unusedFeedbackBox),
            ClipPicker(FakeClipLibrary(), Random(1)),
            FakeCarTools(mapOf("read_freeze_frame" to "none"), takesMs = toolMs, snapshot = gtiWithACatalystCode),
            noGuestReads,
            FakeVehicleKnowledge(),
            FakeMemory(),
            CallLog(VoiceLog { log += it }),
            { TimeZone.UTC },
            scope.testScheduler.timeSource,
        )
    }

    private fun text(words: String) = listOf(ModelEvent.Text(words))

    private suspend fun TestScope.afterTyping(call: Call, vararg said: String): Call {
        val calling = launch { call.call.run() }
        delay(3_000)
        said.forEach {
            call.call.type(it)
            delay(8_000)
        }
        calling.cancel()
        return call
    }

    @Test
    fun aLaughingAnswerLaughsOnceAndItsWordsHoldNoMarkup() = runTest {
        val call = afterTyping(Call(this, listOf(text("[tone:laughing] Fair enough. It can wait. Drive safe."), text("Sure."))), "Not today.", "Thanks.")
        assertEquals(listOf("Fair enough." to Tone.Laughing, "It can wait." to Tone.Relaxed, "Drive safe." to Tone.Relaxed), call.said.take(3))
        assertEquals(1, call.call.transcript.value.count { it.text == "Fair enough. It can wait. Drive safe." }, "${call.call.transcript.value}")
        assertEquals(ModelMessage.OttoSaid("Fair enough. It can wait. Drive safe."), call.model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().last())
    }

    @Test
    fun aLaughingAnswerWithAToolInTheMiddleLaughsOnce() = runTest {
        val rounds = listOf(listOf(ModelEvent.Text("[tone:laughing] Ha, let me look."), readFreezeFrame), text("[tone:laughing] Nothing odd. You're good."))
        val call = afterTyping(Call(this, rounds), "Bet it broke just to spite me.")
        assertEquals(listOf("Ha, let me look." to Tone.Laughing, "Nothing odd." to Tone.Relaxed, "You're good." to Tone.Relaxed), call.said)
    }

    @Test
    fun aLaughAfterTheAppSpokeFirstIsRelaxedAndLeavesTheNextAnswerItsLaugh() = runTest {
        val rounds = listOf(listOf(readFreezeFrame), text("[tone:laughing] Nothing odd."), text("[tone:laughing] Fair enough."))
        val call = afterTyping(Call(this, rounds, toolMs = 500), "How was it running?", "Not today.")
        assertEquals(listOf("Nothing odd." to Tone.Relaxed, "Fair enough." to Tone.Laughing), call.said.takeLast(2))
        assertEquals(1, call.log.count { it == dropped }, "${call.log}")
    }

    @Test
    fun aSecondLaughWithinSixUserTurnsIsRelaxedAndMarkedAndTheSeventhTurnLaughsAgain() = runTest {
        val call = afterTyping(Call(this, List(7) { text("[tone:laughing] Fair enough.") }), "One", "Two", "Three", "Four", "Five", "Six", "Seven")
        assertEquals(listOf(Tone.Laughing) + List(5) { Tone.Relaxed } + Tone.Laughing, call.said.map { it.second })
        assertEquals(5, call.log.count { it == dropped }, "${call.log}")
    }

    @Test
    fun aUserWhoJokesAboutADangerGetsTheAdvisorAndTheNextAnswerStillLaughs() = runTest {
        val rounds = listOf(text("[tone:laughing] Well, that wakes you up. Have a shop look today."), text("[tone:laughing] Fair enough."))
        val call = afterTyping(Call(this, rounds), "My brakes went to the floor, haha.", "Not today.")
        assertEquals(listOf("Well, that wakes you up." to Tone.Advisor, "Have a shop look today." to Tone.Advisor, "Fair enough." to Tone.Laughing), call.said)
        assertEquals(1, call.log.count { it == "tone_guard from=laughing to=advisor" }, "${call.log}")
    }

    @Test
    fun aRulesToneWinsOverALaughAndDoesNotUseItUp() = runTest {
        val call = afterTyping(Call(this, listOf(text("[tone:laughing] Sure."), text("[tone:laughing] Fair enough."))), "Say that again?", "Not today.")
        assertEquals(listOf("Sure." to Tone.Slower, "Fair enough." to Tone.Laughing), call.said)
        assertEquals(0, call.log.count { it == dropped }, "${call.log}")
    }
}
