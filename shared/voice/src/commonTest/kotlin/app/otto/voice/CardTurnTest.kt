package app.otto.voice

import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CardTurnTest {
    private val cards = CallCards()
    private val live = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(coolant(2 to 88.0, 9 to 92.0)))
    private val tools = FakeCarTools(mapOf(OttoTool.SummarizeLiveData.toolName to "Live values over the last 30 s: ..."), snapshot = gtiWithACatalystCode, window = live)

    private val readFrame = ModelEvent.ToolCall(OttoTool.ReadFreezeFrame.toolName, emptyMap())

    private fun TestScope.answerer(vararg rounds: List<ModelEvent>, carTools: CarTools = tools) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList()),
        carTools,
        KnownIssues(FakeVehicleKnowledge()),
        FakeMemory(),
        TurnTimer(testScheduler.timeSource, RecordedMarks()),
        unusedConsultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { TimeZone.UTC },
        cards = cards,
    )

    @Test
    fun ottosReplyNamingTheStoredCodeShowsItsCardWithNoExtraRound() = runTest {
        val why = ModelMessage.UserSaid("Why is my check engine light on?")
        val otto = answerer(listOf(ModelEvent.Text("Your GTI has P0420 stored.")))
        val said = otto.answer(why).words()
        otto.played(why, said.joinToString("").length)
        assertEquals(listOf("Your GTI has P0420 stored."), said)
        assertEquals(CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1"), cards.deck.value.shown)
    }

    @Test
    fun aLiveDataToolResultInTheTurnShowsAGauge() = runTest {
        val summarize = ModelEvent.ToolCall(OttoTool.SummarizeLiveData.toolName, mapOf(OttoTool.SECONDS_ARGUMENT to "30"))
        answerer(listOf(summarize), listOf(ModelEvent.Text("It held steady."))).answer(ModelMessage.UserSaid("How was the coolant temperature on that drive?")).words()
        assertEquals("coolant temperature", cards.deck.value.shown?.subject)
    }

    @Test
    fun aLiveAnswerGivenWithoutTheToolShowsTheGaugeTheUserAskedAbout() = runTest {
        answerer(listOf(ModelEvent.Text("It reads 92 degrees, right where it should be."))).answer(ModelMessage.UserSaid("What's my coolant temp now?")).words()
        assertEquals(listOf("coolant temperature"), cards.deck.value.cards.map { it.subject })
    }

    @Test
    fun aLiveAnswerShowsOneGaugeWhenTheToolAlsoRan() = runTest {
        val summarize = ModelEvent.ToolCall(OttoTool.SummarizeLiveData.toolName, mapOf(OttoTool.SECONDS_ARGUMENT to "30"))
        answerer(listOf(summarize), listOf(ModelEvent.Text("It held steady."))).answer(ModelMessage.UserSaid("How was the coolant temperature?")).words()
        assertEquals(1, cards.deck.value.shows)
    }

    @Test
    fun askingForTheServiceHistoryShowsItsCardWithNoToolCall() = runTest {
        answerer(listOf(ModelEvent.Text("Nothing logged yet."))).answer(ModelMessage.UserSaid("Pull up my service history.")).words()
        assertEquals(CallCard.ServiceHistory(emptyList(), Units.UsCustomary), cards.deck.value.shown)
    }

    @Test
    fun readingTheFreezeFrameShowsItsCardWithTheFramesValues() = runTest {
        val frameTools = LiveCarTools(FakeCarReadings(frame = misfireFrame), gtiWithACatalystCode)
        answerer(listOf(readFrame), listOf(ModelEvent.Text("It was idling.")), carTools = frameTools).answer(ModelMessage.UserSaid("What was it doing when the light came on?")).words()
        assertEquals(CallCard.FreezeFrame(misfireFrame), cards.deck.value.shown)
    }

    @Test
    fun aCarWithNoFreezeFrameStoredShowsNoCard() = runTest {
        val frameTools = LiveCarTools(FakeCarReadings(frame = StoredFrame.NoneStored), gtiWithACatalystCode)
        answerer(listOf(readFrame), listOf(ModelEvent.Text("No freeze frame is stored.")), carTools = frameTools).answer(ModelMessage.UserSaid("What was it doing?")).words()
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun ottoAnsweringFromTheSavedFreezeFrameShowsItWithNoToolCall() = runTest {
        tools.snapshot = civicWithAMisfireFrame
        answerer(listOf(ModelEvent.Text("When the car stored P0301, it recorded 1726 rpm."))).answer(ModelMessage.UserSaid("What was it doing when the light came on?")).words()
        assertEquals(CallCard.FreezeFrame(misfireFrame), cards.deck.value.shown)
    }

    @Test
    fun smallTalkShowsNoCard() = runTest {
        answerer(listOf(ModelEvent.Text("Any time. Drive safe."))).answer(ModelMessage.UserSaid("Thanks, Otto.")).words()
        assertEquals(emptyList(), cards.deck.value.cards)
    }
}
