package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class HardCaseOfferTest {
    private val log = mutableListOf<String>()
    private val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
    private val consult = ModelEvent.ToolCall("consult", mapOf("question" to "Why does it not start in the morning?"))
    private val stillWontStart = ModelMessage.UserSaid("I replaced the coil and it still won't start in the morning.")
    private val offer = listOf(OttoBrief.DEEPER_LOOK_OFFER)

    private fun TestScope.answerer(model: FakeLanguageModel, consultant: Consultant = unusedConsultant, car: CarSnapshot = gtiNotSetUp) =
        ModelAndTools(model, FakeCarTools(readings, snapshot = car), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), consultant, log::add, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun words(text: String) = listOf<ModelEvent>(ModelEvent.Text(text))

    private fun notes(request: ModelRequest): List<String> = ModelPrompt.turns(request).filterIsInstance<PromptTurn.Note>().map { it.text }

    @Test
    fun aHardCaseWithNoCodesAndNoAdapterIsOfferedAndRunsOnAYes() = runTest {
        val consultant = FakeConsultant()
        val answerer = answerer(model(listOf(consult), listOf(consult), words("I would test the purge valve.")), consultant)
        assertEquals(offer, answerer.answer(stillWontStart).words())
        assertEquals(emptyList(), consultant.asked)
        answerer.answer(ModelMessage.UserSaid("Yes.")).words()
        assertEquals(ConsultWhy.OfferAfterHardCase, consultant.asked.single().why)
        assertEquals(listOf("consult offered ground=offer_after_hard_case", "consult ran why=offer_after_hard_case outcome=answered reused=false"), log)
    }

    @Test
    fun theModelHearsOfTheHardCaseInANoteAfterTheCachedPartOfTheTurnThatHoldsIt() = runTest {
        val model = model(words("Hi."), words("Tell me more."))
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserSaid("Hey Otto.")).words()
        answerer.answer(stillWontStart).words()
        val (before, hard) = model.asked
        val line = OttoBrief.hardCaseOpen(HardCase.PartDidNotFixIt)
        assertTrue(line !in notes(before))
        assertEquals(1, notes(hard).count { it == line })
        assertEquals(before.brief to before.facts, hard.brief to hard.facts)
        val turns = ModelPrompt.turns(hard)
        assertTrue(turns.indexOf(PromptTurn.Note(line)) > turns.indexOf(PromptTurn.Said(stillWontStart)))
    }

    @Test
    fun anOfferTurnedDownIsNotMadeAgainInTheCall() = runTest {
        val model = model(listOf(consult), words("Okay. When does it happen?"), listOf(consult), words("Let's test the sensor."))
        val answerer = answerer(model)
        assertEquals(offer, answerer.answer(stillWontStart).words())
        answerer.answer(ModelMessage.UserSaid("No thanks.")).words()
        assertEquals(listOf("Let's test the sensor."), answerer.answer(ModelMessage.UserSaid("The shop couldn't find anything either.")).words())
        assertTrue(model.asked.drop(1).all { it.hardCase == null })
        assertEquals("consult refused reason=no_explicit_ask", log.last())
    }

    @Test
    fun afterADeeperLookTheHardCaseIsNotOfferedAgain() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(consult), words("I would test the purge valve."), words("Sorry to hear that."))
        val answerer = answerer(model, consultant)
        answerer.answer(ModelMessage.UserSaid("Can you take a deeper look?")).words()
        answerer.answer(stillWontStart).words()
        assertNull(model.asked.last().hardCase)
    }

    @Test
    fun aDeeperLookThatWasCutOffOrFailedLeavesTheOfferOpen() = runTest {
        val open = listOf(FakeConsultant(), FakeConsultant(ConsultReply.Failed("down")), FakeConsultant(ConsultReply.StillRunning)).mapIndexed { at, consultant ->
            val model = model(listOf(consult), words("Tell me more."), words("Tell me more."))
            val answerer = answerer(model, consultant)
            val asking = launch { answerer.answer(ModelMessage.UserSaid("Can you take a deeper look?")).collect {} }
            if (at == 0) {
                delay(800)
                asking.cancel()
            }
            asking.join()
            answerer.answer(stillWontStart).words()
            model.asked.last().hardCase
        }
        assertEquals(List(3) { HardCase.PartDidNotFixIt }, open)
    }

    @Test
    fun aHardCaseIsNotOfferedOnceTheCallHasNoDeeperLookLeft() = runTest {
        val model = model(listOf(consult), listOf(consult), words("Tell me more."))
        val answerer = answerer(model, FakeConsultant(ConsultReply.Failed("down")))
        repeat(ConsultGate.MOST_IN_A_CALL) { answerer.answer(ModelMessage.UserSaid("Can you take a deeper look?")).words() }
        answerer.answer(stillWontStart).words()
        assertNull(model.asked.last().hardCase)
    }

    @Test
    fun theOfferWaitsWhileTheUserNamesADangerOrThereIsNoCar() {
        val danger = "I replaced the coil and it still smells like gas."
        assertNull(HardCaseOffer().due(listOf(ModelMessage.UserSaid(danger)), gtiNotSetUp))
        assertNull(HardCaseOffer().due(listOf(stillWontStart), CarSnapshot.NoCar))
        assertEquals(HardCase.PartDidNotFixIt, HardCaseOffer().due(listOf(stillWontStart), gtiNotSetUp))
    }

    @Test
    fun anOfferTheUserTalkedOverIsMadeAgainOnlyWhenTheyAnsweredItWithAYes() {
        fun due(heard: String, vararg answers: String) =
            HardCaseOffer().due(listOf(stillWontStart, ModelMessage.OttoSaid(heard)) + answers.map(ModelMessage::UserSaid), gtiNotSetUp)
        val cutOff = "I could dig into this one properly."
        assertEquals(HardCase.PartDidNotFixIt, due(cutOff, "Yeah."))
        assertNull(due(cutOff, "No, just tell me."))
        assertNull(due(cutOff, "Yeah.", "It still won't start."))
        assertEquals(HardCase.PartDidNotFixIt, due("I see. When does it happen?", "After a long drive."))
        assertNull(due("Want me to take a deeper look?", "What would you check?"))
    }
}
