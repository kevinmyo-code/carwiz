package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class UserCueTurnTest {
    private val marks = RecordedMarks()
    private val oil = ModelMessage.UserSaid("How often should I change the oil?")
    private val oilAnswer = "Every 5,000 to 7,500 miles, or once a year."

    private fun TestScope.answerer(model: FakeLanguageModel) =
        ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private suspend fun ModelAndTools.afterTheOilAnswer(): ModelAndTools = apply {
        answer(oil).toList()
        marks.marks.clear()
    }

    @Test
    fun aRepeatSpeaksTheReplySlowerWhateverTagTheModelWrites() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:advisor] $oilAnswer")), listOf(ModelEvent.Text("[tone:advisor] Sure, slower: about every 6,000 miles.")))
        val said = answerer(model).afterTheOilAnswer().answer(ModelMessage.UserSaid("Can you say that again?")).toList()
        assertEquals(listOf(ReplyText("Sure, slower: about every 6,000 miles.", Tone.Slower)), said)
        assertEquals(UserCue.Repeat, model.asked.last().cue)
        assertEquals(listOf(TurnMark.UserCueRead(UserCue.Repeat, CueSource.Words)), marks.all<TurnMark.UserCueRead>())
        assertEquals(listOf(TurnMark.ToneSet(Tone.Slower, ToneSource.Rule)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun aFrustratedUserIsAnsweredInTheSorryTone() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:relaxed] I hear you, sorry. It's a Honda.")))
        val said = answerer(model).answer(ModelMessage.UserSaid("You're not listening, I already told you it's a Honda.")).toList()
        assertEquals(listOf(ReplyText("I hear you, sorry. It's a Honda.", Tone.Sorry)), said)
        assertEquals(UserCue.Frustrated, model.asked.single().cue)
        assertEquals(listOf(TurnMark.UserCueRead(UserCue.Frustrated, CueSource.Words)), marks.all<TurnMark.UserCueRead>())
        assertEquals(listOf(TurnMark.ToneSet(Tone.Sorry, ToneSource.Rule)), marks.all<TurnMark.ToneSet>())
    }

    @Test
    fun theSameQuestionAskedAgainIsMarkedAsFrustrationFromTheHistory() = runTest {
        val model = model(listOf(ModelEvent.Text(oilAnswer)))
        answerer(model).afterTheOilAnswer().answer(oil).toList()
        assertEquals(listOf(TurnMark.UserCueRead(UserCue.Frustrated, CueSource.History)), marks.all<TurnMark.UserCueRead>())
    }

    @Test
    fun aTurnWithNoCueKeepsTheModelsToneAndAsksWithNoCue() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:concerned] P0420 means the catalytic converter is weak.")))
        val said = answerer(model).answer(ModelMessage.UserSaid("What does P0420 mean?")).toList()
        assertEquals(listOf(ReplyText("P0420 means the catalytic converter is weak.", Tone.Concerned)), said)
        assertNull(model.asked.single().cue)
        assertEquals(emptyList(), marks.all<TurnMark.UserCueRead>())
    }

    @Test
    fun theCueRidesOnlyOnItsOwnTurnAndTheHistoryKeepsTheUsersOwnWords() = runTest {
        val model = model(listOf(ModelEvent.Text(oilAnswer)))
        val otto = answerer(model).afterTheOilAnswer()
        otto.answer(ModelMessage.UserSaid("Say that again?")).toList()
        otto.answer(ModelMessage.UserSaid("Thanks, and the filter?")).toList()
        val last = model.asked.last()
        assertNull(last.cue)
        assertEquals(listOf(oil, ModelMessage.UserSaid("Say that again?"), ModelMessage.UserSaid("Thanks, and the filter?")), last.conversation.filterIsInstance<ModelMessage.UserSaid>())
    }

    @Test
    fun aGuessThatCarriesTheSameCueIsKept() = runTest {
        val model = model(listOf(ModelEvent.Text(oilAnswer)))
        val otto = answerer(model).afterTheOilAnswer()
        val speculation = otto.speculate(this, ModelMessage.UserSaid("can you say that again"))
        delay(100)
        otto.answer(ModelMessage.UserSaid("Can you say that again?"), speculation).toList()
        assertEquals(UserCue.Repeat, model.asked.last().cue)
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
    }

    @Test
    fun swearingAloneLeavesTheModelsToneAndAddsNoLine() = runTest {
        listOf(
            "[tone:steady] Pull over when it's safe." to ToneRead(Tone.Steady, ToneSource.Model),
            "[tone:advisor] Pull over when it's safe." to ToneRead(Tone.Advisor, ToneSource.Model),
            "Pull over when it's safe." to ToneRead(Tone.Advisor, ToneSource.Default),
        ).forEach { (reply, read) ->
            marks.marks.clear()
            val model = model(listOf(ModelEvent.Text(reply)))
            val said = answerer(model).answer(ModelMessage.UserSaid("Oh shit, the oil light is flashing on the highway.")).toList()
            assertEquals(listOf(ReplyText("Pull over when it's safe.", read.tone)), said, reply)
            assertNull(model.asked.single().cue?.line, reply)
            assertEquals(listOf(TurnMark.UserCueRead(UserCue.Swearing, CueSource.Words)), marks.all<TurnMark.UserCueRead>(), reply)
            assertEquals(listOf(TurnMark.ToneSet(read.tone, read.source)), marks.all<TurnMark.ToneSet>(), reply)
        }
    }

    @Test
    fun aRealFrustrationCueStillBeatsASteadyTag() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:steady] Sorry, you said it's a Honda.")))
        val said = answerer(model).answer(ModelMessage.UserSaid("You're not listening.")).toList()
        assertEquals(listOf(ReplyText("Sorry, you said it's a Honda.", Tone.Sorry)), said)
        assertEquals(UserCue.Frustrated.line, model.asked.single().cue?.line)
    }

    @Test
    fun aRepeatStillBeatsASteadyTag() = runTest {
        val model = model(listOf(ModelEvent.Text(oilAnswer)), listOf(ModelEvent.Text("[tone:steady] Sure, again.")))
        val said = answerer(model).afterTheOilAnswer().answer(ModelMessage.UserSaid("Say that again?")).toList()
        assertEquals(listOf(ReplyText("Sure, again.", Tone.Slower)), said)
    }

    @Test
    fun aRepeatOpensOnAWordOrTwoAndFrustrationGetsOneSorry() {
        assertEquals(
            "The user asked you to say that again. Start with a word or two, such as \"Sure\", then give your last answer again, shorter and in simpler words.",
            UserCue.Repeat.line,
        )
        assertEquals(
            "The user sounds frustrated. Say sorry once, in two or three words, then give the answer they were after in one short sentence.",
            UserCue.Frustrated.line,
        )
    }

    @Test
    fun aQuestionAboutACodeAsksForTheLikeliestCauseFirstAndTheCodeOnceWithNoOfficialTitle() {
        assertEquals(
            "Call code_playbook with the car's code now, before you answer, and follow its causes, fix, and guided test, the likeliest cause first. " +
                "If you have not named the code yet in this call, say the code itself exactly as the car facts write it, such as P0420, " +
                "and then what it means in plain words, never its official title.",
            UserCue.CodesAsked.line,
        )
    }
}
