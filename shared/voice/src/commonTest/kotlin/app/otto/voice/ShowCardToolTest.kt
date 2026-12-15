package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ShowCardToolTest {
    private val cards = CallCards()
    private val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
    private val showCode = ModelEvent.ToolCall(OttoTool.ShowCard.toolName, mapOf(CardKind.KIND_ARGUMENT to "trouble_code", CardKind.SUBJECT_ARGUMENT to "P0420"))

    private fun TestScope.answerer(vararg rounds: List<ModelEvent>) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList()),
        tools,
        KnownIssues(FakeVehicleKnowledge()),
        TurnTimer(testScheduler.timeSource, RecordedMarks()),
        unusedConsultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { TimeZone.UTC },
        cards = cards,
    )

    @Test
    fun ottoShowsACodeCardFromTheCarFactsAndTheCarToolsNeverRunIt() = runTest {
        val said = answerer(listOf(ModelEvent.Text("You have P0420. "), showCode), listOf(ModelEvent.Text("It's the catalyst."))).answer(ModelMessage.UserSaid("Why is my check engine light on?")).words()
        assertEquals(listOf("You have P0420. ", "\n", "It's the catalyst."), said)
        assertEquals(CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1"), cards.deck.value.shown)
        assertTrue(tools.ran.isEmpty())
    }

    @Test
    fun aTurnWithNoCardCallLeavesTheDeckEmpty() = runTest {
        answerer(listOf(ModelEvent.Text("Glad to help."))).answer(ModelMessage.UserSaid("Thanks, Otto.")).words()
        assertEquals(CardDeck.Empty, cards.deck.value)
    }
}
