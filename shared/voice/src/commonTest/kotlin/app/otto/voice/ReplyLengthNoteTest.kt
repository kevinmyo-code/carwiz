package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ReplyLengthNoteTest {
    private val marks = RecordedMarks()
    private val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
    private val oneCode = ModelEvent.Text("One code.")
    private val lengthNotes = ReplyLength.entries.map { PromptTurn.Note(it.note) }

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools(mapOf("read_codes" to "P0420"))) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun FakeLanguageModel.prompts() = asked.map { ModelPrompt.turns(it) }

    private fun assertEndsOnItsOnlyLengthNote(length: ReplyLength, prompt: List<PromptTurn>) {
        assertEquals(PromptTurn.Note(length.note), prompt.last())
        assertEquals(1, prompt.count { it in lengthNotes })
    }

    @Test
    fun aPlainQuestionEndsOnTheShortNote() = runTest {
        val model = model(listOf(oneCode))
        answerer(model).answer(ModelMessage.UserSaid("Any codes?")).words()
        assertEndsOnItsOnlyLengthNote(ReplyLength.Short, model.prompts().single())
    }

    @Test
    fun anAskForMoreEndsOnTheFullNoteWhichSaysHowLongTheAnswerMayBe() = runTest {
        val model = model(listOf(oneCode))
        answerer(model).answer(ModelMessage.UserSaid("Tell me more.")).words()
        val note = "The user wants more this time. Give up to five short sentences, about 70 words in all, one step or one point in each, in the order they need them."
        assertEquals(PromptTurn.Note(note), model.prompts().single().last())
    }

    @Test
    fun aYesToOttosOwnOfferToTellMoreEndsOnTheFullNote() = runTest {
        val model = model(listOf(ModelEvent.Text("It's the thermostat. Want me to walk you through it?")), listOf(oneCode))
        val otto = answerer(model)
        otto.answer(ModelMessage.UserSaid("Why does it run cold?")).words()
        otto.answer(ModelMessage.UserSaid("Yeah.")).words()
        val (question, yes) = model.prompts()
        assertEndsOnItsOnlyLengthNote(ReplyLength.Short, question)
        assertEndsOnItsOnlyLengthNote(ReplyLength.Full, yes)
    }

    @Test
    fun theNoteComesAfterTheToolAnswersAndAfterTheNoteThatWithholdsTools() = runTest {
        val model = model(listOf(readCodes), listOf(readCodes), listOf(oneCode))
        answerer(model).answer(ModelMessage.UserSaid("Any codes?")).words()
        val (first, second, last) = model.prompts()
        assertEndsOnItsOnlyLengthNote(ReplyLength.Short, first)
        assertEndsOnItsOnlyLengthNote(ReplyLength.Told, second)
        assertEndsOnItsOnlyLengthNote(ReplyLength.Told, last)
        assertEquals(PromptTurn.Said(ModelMessage.ToolAnswered("read_codes", "P0420")), second[second.lastIndex - 1])
        assertEquals(PromptTurn.Note(ModelPrompt.ANSWER_WITHOUT_TOOLS), last[last.lastIndex - 1])
    }

    @Test
    fun theNoteComesAfterTheCueSoARepeatedAnswerKeepsBoth() = runTest {
        val model = model(listOf(oneCode))
        val otto = answerer(model)
        otto.answer(ModelMessage.UserSaid("Any codes?")).words()
        otto.answer(ModelMessage.UserSaid("Say that again?")).words()
        val prompt = model.prompts().last()
        assertEndsOnItsOnlyLengthNote(ReplyLength.Short, prompt)
        assertEquals(PromptTurn.Note(UserCue.Repeat.line!!), prompt[prompt.lastIndex - 1])
    }

    @Test
    fun aTurnTheAppStartedCarriesNoLengthNote() = runTest {
        val model = model(listOf(ModelEvent.Text("Your engine's running hot.")))
        answerer(model).answer(ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)))).words()
        assertEquals(0, model.prompts().single().count { it in lengthNotes })
    }

    @Test
    fun theRoundAfterASaveTheAppToldCarriesNoLengthNote() = runTest {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48200"))
        val model = model(listOf(save), emptyList())
        val tools = SavingCarTools(gtiWithACatalystCode, gtiWithACatalystCode, Instant.parse("2026-12-13T09:00:00Z"))
        answerer(model, tools).answer(ModelMessage.UserSaid("It's at 48,200 miles.")).words()
        val (first, second) = model.prompts()
        assertEndsOnItsOnlyLengthNote(ReplyLength.Short, first)
        val told = assertIs<ModelMessage.ToolAnswered>(assertIs<PromptTurn.Said>(second.last()).message)
        assertTrue("48,200 miles" in told.told.orEmpty(), "$told")
        assertEquals(0, second.count { it in lengthNotes })
    }

    @Test
    fun theRoundAfterAFalseClaimEndsOnItsCorrection() = runTest {
        val model = model(listOf(ModelEvent.Text("I saved that for you.")), listOf(oneCode))
        answerer(model).answer(ModelMessage.UserSaid("It's at 48,200 miles.")).words()
        val second = model.prompts()[1]
        assertEquals(PromptTurn.Said(ToolClaim.Saved.note), second.last())
        assertEquals(0, second.count { it in lengthNotes })
    }

    @Test
    fun aGuessThatAsksForMoreIsKeptWithTheSameNoteAsTheFinalWords() = runTest {
        val model = model(listOf(oneCode))
        val otto = answerer(model)
        val guess = otto.speculate(this, ModelMessage.UserSaid("walk me through it"))
        delay(100)
        otto.answer(ModelMessage.UserSaid("Walk me through it."), guess).words()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
        assertEndsOnItsOnlyLengthNote(ReplyLength.Full, model.prompts().single())
    }
}
