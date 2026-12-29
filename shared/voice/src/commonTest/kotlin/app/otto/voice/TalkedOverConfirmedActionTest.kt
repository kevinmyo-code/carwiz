package app.otto.voice

import app.otto.model.CarId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class TalkedOverConfirmedActionTest {
    private val cards = CallCards()
    private val log = mutableListOf<String>()
    private val yes = ModelMessage.UserSaid("Yes.")
    private val clearMyCodes = ModelMessage.UserSaid("Clear my codes.")
    private val didItWork = ModelMessage.UserSaid("Thanks. Did that work?")
    private val clearCall = listOf<ModelEvent>(ModelEvent.ToolCall(OttoTool.ClearCodes.toolName, emptyMap()))
    private val sendCall = listOf<ModelEvent>(ModelEvent.ToolCall(OttoTool.SendFeedback.toolName, mapOf("type" to "problem", "summary" to "the map freezes")))
    private val okay = listOf<ModelEvent>(ModelEvent.Text("Okay."))
    private val cleared = ClearOutcome.Sent(ClearSent.Cleared)

    private class Clearing(val fake: FakeCarTools = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = obdLinkConnected), private val outcome: () -> ClearOutcome) : CarTools by fake {
        var checks = 0
        var clears = 0

        override suspend fun clearCheck(): ClearStart = ClearStart.Ready(listOf("P0420")).also { checks++ }

        override suspend fun clearCodes(): ClearOutcome {
            clears++
            delay(CLEAR_MS)
            return outcome()
        }
    }

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel, tools: CarTools = FakeCarTools(), box: FeedbackBox = FakeFeedbackBox(), timer: TurnTimer = TurnTimer(testScheduler.timeSource, RecordedMarks())) = ModelAndTools(
        model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, log::add,
        SaveConfirmations(Random(1)), FeedbackTool(box, RecentTurnMarks(), log::add), { TimeZone.UTC }, cards = cards,
    )

    private fun ModelRequest.toolResults() = conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    private fun ModelRequest.appRan() = conversation.filterIsInstance<ModelMessage.AppRan>().map { it.text }

    private suspend fun TestScope.cutOff(answerer: ModelAndTools, turn: ModelMessage.UserSaid) {
        val answering = launch { answerer.answer(turn).collect {} }
        delay(1_000)
        answerer.interrupted()
        answering.cancelAndJoin()
    }

    @Test
    fun wordsOverAClearNeverCallItUnsentAndItsResultIsToldOnce() = runTest {
        val tools = Clearing { cleared }
        val model = model(clearCall, okay, okay)
        var backs = 0
        val answerer = answerer(model, tools).also { it.runToolsIn(backgroundScope) { backs++ } }
        answerer.answer(clearMyCodes).words()
        cutOff(answerer, yes)

        answerer.answer(didItWork).words()
        assertEquals(listOf(ClearWords.QUESTION.underWay), model.asked.last().toolResults())
        assertTrue(answerer.lookingUp)

        delay(CLEAR_MS)
        assertEquals(1, backs)
        assertTrue(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
        assertEquals("Cleared", (cards.deck.value.shown as CallCard.Facts).title)
        assertEquals(listOf("Okay."), answerer.answer(ModelMessage.AppNoticed.ToolsBack).words())
        assertEquals(listOf(ClearWords.result(cleared)), model.asked.last().toolResults())
        assertTrue("Tell the user: ${ClearWords.line(cleared)}" in model.asked.last().appRan().single())

        assertTrue(!answerer.answers(ModelMessage.AppNoticed.ToolsBack) && !answerer.lookingUp)
        assertEquals(1, tools.clears)
    }

    @Test
    fun aClearAskedForAgainWhileOneRunsIsNotAskedOrSentAgain() = runTest {
        val tools = Clearing { cleared }
        val model = model(clearCall, clearCall, okay, okay)
        val answerer = answerer(model, tools).also { it.runToolsIn(backgroundScope) {} }
        answerer.answer(clearMyCodes).words()
        cutOff(answerer, yes)
        answerer.answer(clearMyCodes).words()
        answerer.answer(yes).words()
        assertEquals(1 to 1, tools.checks to tools.clears)
    }

    @Test
    fun aClearThatEndsAfterTheCallMovedToAnotherCarShowsNoCardAndNamesItsCar() = runTest {
        val tools = Clearing { cleared }
        val model = model(clearCall, okay)
        val answerer = answerer(model, tools).also { it.runToolsIn(backgroundScope) {} }
        answerer.answer(clearMyCodes).words()
        cutOff(answerer, yes)
        tools.fake.snapshot = civicWithTwoCodes.copy(id = CarId("Civic"))
        delay(CLEAR_MS)
        assertEquals(emptyList(), cards.deck.value.cards)
        answerer.answer(didItWork).words()
        assertTrue("It was about the ${gtiWithACatalystCode.car}" in model.asked.last().appRan().single())
    }

    @Test
    fun aClearThatBreaksAfterTheUserSpokeIsToldAsAFailure() = runTest {
        val model = model(clearCall, okay)
        val answerer = answerer(model, Clearing { error("the garage file is full") }).also { it.runToolsIn(backgroundScope) {} }
        answerer.answer(clearMyCodes).words()
        cutOff(answerer, yes)
        delay(CLEAR_MS)
        answerer.answer(didItWork).words()
        assertEquals(listOf(OttoBrief.TOOL_GAVE_NO_ANSWER), model.asked.last().toolResults())
        assertTrue(ToolsBackNotice.FAILED in model.asked.last().appRan().single())
        assertEquals("background tool failed tool=clear_codes error=IllegalStateException", log.last())
    }

    @Test
    fun aReportSentOnALaterTurnAndTalkedOverIsNotCalledUnsent() = runTest {
        val model = model(sendCall, okay, okay, okay)
        val answerer = answerer(model, box = FakeFeedbackBox({ FeedbackSent.Saved }, takesMs = CLEAR_MS)).also { it.runToolsIn(backgroundScope) {} }
        answerer.answer(ModelMessage.UserSaid("Tell the team that the map freezes.")).words()
        answerer.answer(ModelMessage.UserSaid("What does P0420 mean?")).words()
        cutOff(answerer, ModelMessage.UserSaid(CallCard.Report.SEND_WORDS))
        answerer.answer(didItWork).words()
        assertEquals(listOf(FeedbackOutcome.QUESTION.underWay), model.asked.last().toolResults())
        delay(CLEAR_MS)
        assertEquals(ReportState.Saved, (cards.deck.value.shown as CallCard.Report).state)
        answerer.answer(ModelMessage.AppNoticed.ToolsBack).words()
        assertEquals(listOf(FeedbackOutcome.SAVED), model.asked.last().toolResults())
    }

    @Test
    fun ottoMaySayThatAReportIsSavedWhenItsResultComesBack() = runTest {
        val saved = OttoBrief.FEEDBACK_SAVED
        val answerer = answerer(model(sendCall, listOf(ModelEvent.Text(saved))), box = FakeFeedbackBox({ FeedbackSent.Saved }, takesMs = CLEAR_MS)).also { it.runToolsIn(backgroundScope) {} }
        answerer.answer(ModelMessage.UserSaid("Tell the team that the map freezes.")).words()
        cutOff(answerer, yes)
        delay(CLEAR_MS)
        assertEquals(saved, answerer.answer(ModelMessage.AppNoticed.ToolsBack).words().joinToString(""))
    }

    private class ReportCall(val model: FakeLanguageModel, val box: FakeFeedbackBox, val coordinator: CallCoordinator)

    private fun TestScope.reportCall(sendTakesMs: Long, thanks: LongRange): ReportCall {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val model = model(sendCall, okay, okay)
        val box = FakeFeedbackBox(takesMs = sendTakesMs)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(60_000)),
            OnsetTurns(listOf(1_000L..2_000L, 20_000L..20_600L, thanks), endsAtMs = 60_000),
            FakeSpeechToText(clock, heard = listOf("Tell the team that the map freezes.", "Yes.", "Thanks, that map has bugged me all week.")),
            answerer(model, box = box, timer = timer),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock, audioMs = 1_000), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )
        return ReportCall(model, box, coordinator)
    }

    @Test
    fun aReportThatEndsAfterTheNextAnswerIsToldOnceTheLineIsQuiet() = runTest {
        val call = reportCall(sendTakesMs = 6_000, thanks = 22_000L..23_500L)
        call.coordinator.call()
        assertEquals(1, call.box.sent.size)
        val (thanks, unprompted) = call.model.asked.drop(1)
        assertEquals(listOf(FeedbackOutcome.QUESTION.underWay), thanks.toolResults())
        assertEquals(ModelMessage.AppNoticed.ToolsBack, unprompted.conversation.last { it is ModelMessage.FromUser })
        assertTrue("Tell the user: ${OttoBrief.FEEDBACK_SENT}" in unprompted.appRan().single())
        assertEquals(ReportState.Sent, (cards.deck.value.shown as CallCard.Report).state)
    }

    @Test
    fun aReportThatEndsWhileTheUserTalksOverOttoIsToldInTheNextAnswerOnly() = runTest {
        val call = reportCall(sendTakesMs = 2_000, thanks = 21_200L..23_500L)
        call.coordinator.call()
        assertEquals(2, call.model.asked.size)
        val thanks = call.model.asked.last()
        assertEquals(listOf(FeedbackOutcome.SENT), thanks.toolResults())
        assertTrue(OttoBrief.FEEDBACK_SENT in thanks.appRan().single() && "by the way" in thanks.appRan().single())
        assertEquals(1, call.box.sent.size)
    }

    @Test
    fun aHangUpWhileAReportGoesOutEndsTheCallAndTellsNothing() = runTest {
        val call = reportCall(sendTakesMs = 6_000, thanks = 22_000L..23_500L)
        val calling = launch { call.coordinator.call() }
        delay(25_000)
        calling.cancelAndJoin()
        cards.ended()
        delay(60_000)
        assertEquals(2, call.model.asked.size)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(ReportState.Saved, (cards.deck.value.shown as CallCard.Report).state)
    }

    private companion object {
        const val CLEAR_MS = 6_000L
    }
}
