package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ModelAndToolsHeardTest {
    private val clearCodes = ModelEvent.ToolCall("clear_codes", emptyMap())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools()) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private val lowCoolant = listOf(ModelEvent.Text("Your coolant is low. "), ModelEvent.Text("Top it up soon."))
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val howsMyCar = ModelMessage.UserSaid("How's my car?")
    private val clearMyCodes = ModelMessage.UserSaid("Clear my codes.")

    @Test
    fun aReplyHeardOnlyToItsFirstSentenceKeepsOnlyThatSentenceInTheHistory() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(howsMyCar).words()
        otto.heard(howsMyCar, "Your coolant is low. ".length)
        otto.answer(ModelMessage.UserSaid("What else?")).words()
        assertEquals(
            listOf(ModelMessage.UserSaid("How's my car?"), ModelMessage.OttoSaid("Your coolant is low. "), ModelMessage.UserSaid("What else?")),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aRoundCutWhileItStreamsKeepsTheWordsHeardSoFar() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(howsMyCar)
            .onEach { if (it.words.startsWith("Top")) otto.heard(howsMyCar, "Your coolant is low. ".length) }
            .take(2)
            .toList()
        otto.answer(ModelMessage.UserSaid("What else?")).words()
        assertEquals(ModelMessage.OttoSaid("Your coolant is low. "), model.asked.last().conversation[1])
    }

    @Test
    fun aReplyCutBeforeAnyWordWasHeardLeavesNoOttoLineInTheHistory() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(howsMyCar).words()
        otto.heard(howsMyCar, 0)
        otto.answer(ModelMessage.UserSaid("What else?")).words()
        assertEquals(listOf(ModelMessage.UserSaid("How's my car?"), ModelMessage.UserSaid("What else?")), model.asked.last().conversation)
    }

    @Test
    fun wordsHeardLaterComeBackIntoTheHistory() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(howsMyCar).words()
        otto.heard(howsMyCar, 0)
        otto.heard(howsMyCar, "Your coolant is low. Top it up soon.".length)
        otto.answer(ModelMessage.UserSaid("What else?")).words()
        assertEquals(ModelMessage.OttoSaid("Your coolant is low. Top it up soon."), model.asked.last().conversation[1])
    }

    @Test
    fun aToolRoundIsTrimmedAcrossItsCheckingLineAndLineBreaks() = runTest {
        val model = model(
            listOf(ModelEvent.Text("Clearing them."), clearCodes),
            listOf(ModelEvent.Text("Done. The light is off.")),
            okay,
        )
        val otto = answerer(model, FakeCarTools(mapOf("clear_codes" to "cleared")))
        otto.answer(clearMyCodes).words()
        otto.heard(clearMyCodes, "Clearing them.\nDone. ".length)
        otto.answer(ModelMessage.UserSaid("Thanks.")).words()
        assertEquals(
            listOf(ModelMessage.OttoSaid("Clearing them."), ModelMessage.OttoSaid("Done. ")),
            model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>(),
        )
    }

    @Test
    fun wordsHeardOfATurnTheModelNeverSawLeaveTheReplyBeforeIt() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(howsMyCar).words()
        otto.heard(ModelMessage.UserSaid("And?"), 0)
        otto.answer(ModelMessage.UserSaid("Also the oil?")).words()
        assertEquals(ModelMessage.OttoSaid("Your coolant is low. Top it up soon."), model.asked.last().conversation[1])
    }

    @Test
    fun wordsHeardOfAnEarlierTurnWithTheSameWordsLeaveTheLaterTurnAlone() = runTest {
        val model = model(lowCoolant, lowCoolant, okay)
        val otto = answerer(model)
        val first = ModelMessage.UserSaid("Again?")
        otto.answer(first).words()
        otto.answer(ModelMessage.UserSaid("Again?")).words()
        otto.heard(first, 0)
        otto.answer(ModelMessage.UserSaid("Thanks.")).words()
        assertEquals(2, model.asked.last().conversation.count { it == ModelMessage.OttoSaid("Your coolant is low. Top it up soon.") })
    }

    @Test
    fun aRoundWhoseLeadingSpaceIsDroppedAndNoneOfItHeardLeavesNoOttoLineInTheHistory() = runTest {
        val model = model(
            listOf(ModelEvent.Text("Clearing them."), clearCodes),
            listOf(ModelEvent.Text(" Done.")),
            okay,
        )
        val otto = answerer(model, FakeCarTools(mapOf("clear_codes" to "cleared")))
        otto.answer(clearMyCodes).words()
        otto.heard(clearMyCodes, "Clearing them.\n".length)
        otto.answer(ModelMessage.UserSaid("Thanks.")).words()
        assertEquals(listOf(ModelMessage.OttoSaid("Clearing them.")), model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>())
    }
}
