package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ReplyToneTest {
    private val marks = RecordedMarks()
    private val clearCodes = ModelEvent.ToolCall("clear_codes", emptyMap())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools()) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun aTaggedReplyCarriesItsToneAndTheTagReachesNoOne() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:con"), ModelEvent.Text("cerned] Your check engine light is on.")), listOf(ModelEvent.Text("Okay.")))
        val otto = answerer(model)
        val said = otto.answer(ModelMessage.UserSaid("My check engine light came on.")).toList()
        assertEquals(listOf(ReplyText("Your check engine light is on.", Tone.Concerned)), said)
        otto.answer(ModelMessage.UserSaid("It's steady.")).toList()
        assertEquals(ModelMessage.OttoSaid("Your check engine light is on."), model.asked.last().conversation[1])
        assertEquals(listOf(TurnMark.ToneSet(Tone.Concerned, ToneSource.Model), TurnMark.ToneSet(Tone.Advisor, ToneSource.Default)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun aReplyWithNoTagIsSpokenAsTheAdvisorAndMarkedAsTheDefault() = runTest {
        val said = answerer(model(listOf(ModelEvent.Text("Doing well, thanks.")))).answer(ModelMessage.UserSaid("How's your day?")).toList()
        assertEquals(listOf(ReplyText("Doing well, thanks.", Tone.Advisor)), said)
        assertEquals(listOf(TurnMark.ToneSet(Tone.Advisor, ToneSource.Default)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun aTagInARoundWithNoWordsGivesWayToTheTagOfTheFirstRoundThatSpeaks() = runTest {
        val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
        val model = model(
            listOf(ModelEvent.Text("[tone:advisor]"), readCodes),
            listOf(ModelEvent.Text("[tone:concerned] You have P0420.")),
        )
        val tools = FakeCarTools(mapOf("read_codes" to "P0420"), takesMs = 3_000)
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Any codes?")).toList()
        assertEquals(
            listOf(
                ReplyText(OttoBrief.CHECKING_THE_CAR, Tone.Advisor),
                ReplyText("\n", Tone.Advisor),
                ReplyText("You have P0420.", Tone.Concerned),
            ),
            said,
        )
        assertEquals(listOf(TurnMark.ToneSet(Tone.Concerned, ToneSource.Model)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun anUntaggedRoundThatSpeaksTakesTheLastTagOfAnEarlierRoundWithNoWords() = runTest {
        val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
        val model = model(
            listOf(ModelEvent.Text("[tone:advisor]"), readCodes),
            listOf(ModelEvent.Text("[tone:concerned]"), readCodes),
            listOf(ModelEvent.Text("You have P0420.")),
        )
        val said = answerer(model, FakeCarTools(mapOf("read_codes" to "P0420"))).answer(ModelMessage.UserSaid("Any codes?")).toList()
        assertEquals(listOf(ReplyText("You have P0420.", Tone.Concerned)), said)
        assertEquals(listOf(TurnMark.ToneSet(Tone.Concerned, ToneSource.Model)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun anUntaggedReplyAfterAnUntaggedToolRoundIsTheDefault() = runTest {
        val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
        val model = model(listOf(readCodes), listOf(ModelEvent.Text("No codes.")))
        val said = answerer(model, FakeCarTools(mapOf("read_codes" to "none"))).answer(ModelMessage.UserSaid("Any codes?")).toList()
        assertEquals(listOf(ReplyText("No codes.", Tone.Advisor)), said)
        assertEquals(listOf(TurnMark.ToneSet(Tone.Advisor, ToneSource.Default)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun aTagFromAnEarlierTurnNeverCarriesOver() = runTest {
        val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
        val model = model(
            listOf(ModelEvent.Text("[tone:concerned]"), readCodes),
            listOf(ModelEvent.Text("[tone:concerned] You have P0420.")),
            listOf(ModelEvent.Text("Sure.")),
        )
        val otto = answerer(model, FakeCarTools(mapOf("read_codes" to "P0420")))
        otto.answer(ModelMessage.UserSaid("Any codes?")).toList()
        val said = otto.answer(ModelMessage.UserSaid("Thanks.")).toList()
        assertEquals(listOf(ReplyText("Sure.", Tone.Advisor)), said)
    }

    @Test
    fun theFirstRoundThatSpeaksSetsTheToneForTheWholeReply() = runTest {
        val model = model(
            listOf(ModelEvent.Text("[tone:concerned]Clearing them."), clearCodes),
            listOf(ModelEvent.Text("[tone:advisor] Done, the light is off.")),
        )
        val said = answerer(model, FakeCarTools(mapOf("clear_codes" to "cleared"))).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(
            listOf(
                ReplyText("Clearing them.", Tone.Concerned),
                ReplyText("\n", Tone.Advisor),
                ReplyText("Done, the light is off.", Tone.Concerned),
            ),
            said,
        )
        assertEquals(listOf(TurnMark.ToneSet(Tone.Concerned, ToneSource.Model)), marks.all<TurnMark.ToneSet>())
    }
}
