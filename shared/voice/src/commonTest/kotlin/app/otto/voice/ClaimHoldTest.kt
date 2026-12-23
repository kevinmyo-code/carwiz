package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class ClaimHoldTest {
    private val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
    private val saveEngine = ModelEvent.ToolCall("save_car_details", mapOf("engine_liters" to "2.4"))
    private val pluggedIn = ModelMessage.UserSaid("It's plugged in.")

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>, nextTokenMs: Long = 0) =
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList(), nextTokenMs = nextTokenMs)

    private fun connecting(adapterAfter: AdapterSeen = obdLinkConnected, takesMs: Long = 12) =
        FakeCarTools(mapOf("connect_adapter" to "connected"), adapter = AdapterSeen.Never, takesMs = takesMs, adapterAfter = mapOf("connect_adapter" to adapterAfter))

    private fun wordByWord(text: String) = Regex("\\S+\\s*").findAll(text).map { ModelEvent.Text(it.value) }.toList()

    private fun ModelRequest.ottoSaid() = conversation.filterIsInstance<ModelMessage.OttoSaid>().map { it.text }

    @Test
    fun aClaimBeforeAToolCallInTheSameRoundIsNeverSpoken() = runTest {
        val model = model(listOf(ModelEvent.Text("Sure, "), ModelEvent.Text("your adapter's connected."), connect), listOf(ModelEvent.Text("You're connected.")))
        val said = answerer(model, connecting()).answer(pluggedIn).words()
        assertEquals(listOf("Sure, ", "\n", "You're connected."), said)
        assertEquals(listOf("Sure, "), model.asked.last().ottoSaid())
    }

    @Test
    fun aClaimBeforeAFailedConnectIsNeverSpoken() = runTest {
        val model = model(listOf(ModelEvent.Text("It's connected. "), connect), listOf(ModelEvent.Text("It didn't connect. Is the ignition on?")))
        val said = answerer(model, connecting(adapterAfter = AdapterSeen.Never)).answer(pluggedIn).words()
        assertEquals(listOf("It didn't connect. Is the ignition on?"), said)
    }

    @Test
    fun wordsBeforeAToolCallAreSpokenAsTheirClauseEndsNotWhenTheRoundEnds() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me check. "), connect), listOf(ModelEvent.Text("You're connected.")), nextTokenMs = 500)
        val said = answerer(model, connecting()).answer(pluggedIn).map { it.words to testScheduler.currentTime }.toList()
        assertEquals("Let me check. " to 350L, said.first())
    }

    @Test
    fun theVoiceGetsTheSentenceBeforeAToolCallWhileTheToolStillRuns() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me check."), connect), listOf(ModelEvent.Text("You're connected.")))
        val runs = ReplySentences(ToneGuard()) { _, _ -> }.of(this, answerer(model, connecting(takesMs = 5_000)).answer(pluggedIn))
        val handed = List(2) { runs.receive().sentences.first() to testScheduler.currentTime }
        assertEquals(listOf("Let me check." to 350L, "You're connected." to 5_700L), handed)
    }

    @Test
    fun theVoiceGetsTheSentenceBeforeAToolCallWhileTheModelStillWritesTheCall() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me check."), connect), listOf(ModelEvent.Text("You're connected.")), nextTokenMs = 1_000)
        val tools = connecting()
        val first = ReplySentences(ToneGuard()) { _, _ -> }.of(this, answerer(model, tools).answer(pluggedIn)).receive()
        assertEquals("Let me check." to 350L, first.sentences.first() to testScheduler.currentTime)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun wordsWithNoEndMarkGoOutWithTheirBreakWhenTheModelStartsTheCall() = runTest {
        val model = model(listOf(ModelEvent.Text("Sure, let me check"), connect), listOf(ModelEvent.Text("You're connected.")), nextTokenMs = 1_000)
        val said = answerer(model, connecting()).answer(pluggedIn).map { it.words to testScheduler.currentTime }.toList()
        assertEquals(listOf("Sure, " to 350L, "let me check" to 350L, "\n" to 350L, "You're connected." to 1_712L), said)
        assertEquals(listOf("Sure, let me check"), model.asked.last().ottoSaid())
    }

    @Test
    fun aRoundThatHoldsAClaimLetsNothingOutWhileTheModelWritesTheCall() = runTest {
        for (claim in listOf("your adapter's connected.", "your adapter's connected")) {
            val model = model(listOf(ModelEvent.Text("Sure, $claim"), connect), listOf(ModelEvent.Text("You're connected.")), nextTokenMs = 1_000)
            val asked = testScheduler.currentTime
            val said = answerer(model, connecting()).answer(pluggedIn).map { it.words to testScheduler.currentTime - asked }.toList()
            assertEquals(listOf("Sure, " to 350L, "\n" to 1_350L, "You're connected." to 1_712L), said, claim)
        }
    }

    @Test
    fun theVoiceGetsEachSentenceWhenTheModelHasWrittenItsLastWord() = runTest {
        val model = model(wordByWord("That code points to a lean mix. Check the hoses."), nextTokenMs = 100)
        val reply = answerer(model, FakeCarTools()).answer(ModelMessage.UserSaid("What does it mean?"))
        val first = ReplySentences(ToneGuard()) { _, _ -> }.of(this, reply).receive()
        val sentences = first.sentences.map { it to testScheduler.currentTime }.toList()
        assertEquals(listOf("That code points to a lean mix." to 950L, "Check the hoses." to 1_250L), sentences)
    }

    @Test
    fun aFirstClauseThatTurnsIntoAnUnbackedClaimIsNeverSpoken() = runTest {
        val model = model(wordByWord("From here it looks like your adapter's connected now."), listOf(connect), listOf(ModelEvent.Text("You're connected.")))
        val said = answerer(model, connecting()).answer(pluggedIn).words()
        assertEquals(listOf("You're connected."), said)
        assertEquals(emptyList(), model.asked[1].ottoSaid())
    }

    @Test
    fun anUnbackedAdapterClaimIsDroppedAndTheModelIsToldToConnectFirst() = runTest {
        val model = model(listOf(ModelEvent.Text("Great, your adapter's connected. Ask me anything.")), listOf(connect), listOf(ModelEvent.Text("You're connected.")))
        val tools = connecting()
        val said = answerer(model, tools).answer(pluggedIn).words()
        assertEquals(listOf("Great, ", "\n", "You're connected."), said)
        assertEquals(listOf(connect), tools.ran)
        assertTrue(ToolClaim.AdapterConnected.note in model.asked[1].conversation, model.asked[1].conversation.toString())
        assertEquals(listOf("Great, "), model.asked[1].ottoSaid())
    }

    @Test
    fun aBackedAdapterClaimIsSpoken() = runTest {
        val model = model(listOf(ModelEvent.Text("Your adapter's connected. "), ModelEvent.Text("What's up with the car?")))
        val said = answerer(model, FakeCarTools(adapter = obdLinkConnected)).answer(ModelMessage.UserSaid("Hi.")).words()
        assertEquals("Your adapter's connected. What's up with the car?", said.joinToString(""))
        assertEquals(1, model.asked.size)
    }

    @Test
    fun aQuestionOrAConditionalAboutTheAdapterIsSpokenAtOnce() = runTest {
        val model = model(listOf(ModelEvent.Text("Is your adapter connected? "), ModelEvent.Text("Once it's connected, I can read your codes.")))
        val said = answerer(model, FakeCarTools()).answer(ModelMessage.UserSaid("Can you read my codes?")).words()
        assertEquals(listOf("Is your adapter connected? ", "Once it's connected, I can read your codes."), said)
        assertEquals(1, model.asked.size)
    }

    @Test
    fun anUnbackedClaimThatWasTheTurnsOnlyAnswerFailsTheTurnSoOttoApologizesInsteadOfGoingQuiet() = runTest {
        val model = model(listOf(connect), listOf(connect), listOf(ModelEvent.Text("Your adapter's connected.")))
        val tools = connecting(adapterAfter = AdapterSeen.Never)
        val failure = assertFailsWith<VendorFailure> { answerer(model, tools).answer(pluggedIn).words() }
        assertEquals(VendorWait.ModelFirstToken, failure.wait)
        assertEquals(ModelAndTools.MAX_ROUNDS, model.asked.size)
    }

    @Test
    fun aReplyThatSaysItSavedWithNoToolCallIsDroppedAndGetsOneMoreRoundToSaveIt() = runTest {
        val model = model(listOf(ModelEvent.Text("Got it, I've updated your car details.")), listOf(saveEngine), listOf(ModelEvent.Text("")))
        val tools = FakeCarTools(mapOf("save_car_details" to "Saved: engine 2.4 L."))
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("My Accord has the 2.4 liter four cylinder.")).words()
        assertEquals(listOf(saveEngine), tools.ran)
        assertTrue(ToolClaim.Saved.note in model.asked[1].conversation, model.asked[1].conversation.toString())
        assertTrue(said.none { "updated" in it }, said.toString())
    }

    @Test
    fun aReplyThatClaimsNoSaveIsOneRound() = runTest {
        val model = model(listOf(ModelEvent.Text("A 2.4 liter is a solid engine.")))
        val tools = FakeCarTools()
        answerer(model, tools).answer(ModelMessage.UserSaid("My Accord has the 2.4 liter four cylinder.")).words()
        assertEquals(1, model.asked.size)
        assertEquals(emptyList(), tools.ran)
    }
}
