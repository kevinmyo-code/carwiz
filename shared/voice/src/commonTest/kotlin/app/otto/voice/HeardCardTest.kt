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

class HeardCardTest {
    private val cards = CallCards()
    private val catalyst = CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val fine = "Your coolant looks fine. "
    private val named = "Your GTI has P0420 stored."
    private val why = ModelMessage.UserSaid("Why is my check engine light on?")

    private fun TestScope.answerer(vararg rounds: List<ModelEvent>, tools: CarTools = FakeCarTools(snapshot = gtiWithACatalystCode)) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList()),
        tools,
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

    private fun texts(vararg words: String) = words.map { ModelEvent.Text(it) }

    @Test
    fun aCodeCardWaitsUntilItsSentenceIsHeard() = runTest {
        val otto = answerer(texts(fine, named))
        otto.answer(why).words()
        assertEquals(emptyList(), cards.deck.value.cards)
        otto.played(why, fine.length)
        assertEquals(emptyList(), cards.deck.value.cards)
        otto.played(why, (fine + named).length)
        assertEquals(catalyst, cards.deck.value.shown)
    }

    @Test
    fun aCodeOttoSaidInFullBeforeTheCutStillShowsItsCard() = runTest {
        val otto = answerer(texts("$named ", "Ask me anything else."))
        otto.answer(why).words()
        otto.heard(why, "$named ".length)
        assertEquals(catalyst, cards.deck.value.shown)
    }

    @Test
    fun aCodeInWordsTheCutLeftUnsaidShowsNoCard() = runTest {
        val otto = answerer(texts(fine, named))
        otto.answer(why).words()
        otto.heard(why, fine.length)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aCodeCutMidwayShowsNoCard() = runTest {
        val otto = answerer(texts(fine, named))
        otto.answer(why).words()
        otto.heard(why, (fine + "Your GTI has P04").length)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aRoundCutWhileItStreamsNeverShowsACardForTheUnsaidCode() = runTest {
        val otto = answerer(texts(fine, named))
        val decks = mutableListOf<CardDeck>()
        otto.answer(why)
            .onEach { if (it.words.startsWith("Your GTI")) otto.heard(why, fine.length) }
            .onEach { decks += cards.deck.value }
            .take(2)
            .toList()
        decks += cards.deck.value
        assertEquals(listOf(emptyList<CallCard>()), decks.map { it.cards }.distinct())
    }

    @Test
    fun aCodeHeardOnceTheReplyResumesAfterAHoldShowsItsCardAgain() = runTest {
        val otto = answerer(texts(fine, named))
        otto.answer(why).words()
        otto.heard(why, fine.length)
        otto.heard(why, (fine + named).length)
        assertEquals(catalyst, cards.deck.value.shown)
    }

    @Test
    fun aCodeShownInAnEarlierTurnKeepsItsCardWhenItIsNamedAgainInUnsaidWords() = runTest {
        val again = ModelMessage.UserSaid("Tell me more.")
        val otto = answerer(texts(named), texts(fine, "As I said, P0420."))
        otto.answer(why).words()
        otto.played(why, named.length)
        otto.answer(again).words()
        otto.heard(again, fine.length)
        assertEquals(listOf<CallCard>(catalyst), cards.deck.value.cards)
    }

    @Test
    fun theUsersHeardCountForAnEarlierTurnLeavesThisTurnsCardsAlone() = runTest {
        val light = ModelMessage.UserSaid("And the light?")
        val otto = answerer(texts(fine), texts(named))
        otto.answer(why).words()
        otto.answer(light).words()
        otto.played(light, named.length)
        otto.heard(why, 0)
        assertEquals(catalyst, cards.deck.value.shown)
    }

    @Test
    fun aCodeCutMidwayInTheSecondRoundShowsNoCard() = runTest {
        val freezeFrame = ModelEvent.ToolCall(OttoTool.ReadFreezeFrame.toolName, emptyMap())
        val tools = FakeCarTools(mapOf(freezeFrame.name to "No freeze frame."), snapshot = gtiWithACatalystCode)
        val otto = answerer(listOf(ModelEvent.Text("Let me check."), freezeFrame), texts(named), tools = tools)
        otto.answer(why).words()
        otto.heard(why, "Let me check.\nYour GTI has P04".length)
        assertEquals(emptyList(), cards.deck.value.cards)
        otto.heard(why, "Let me check.\n$named".length)
        assertEquals(catalyst, cards.deck.value.shown)
    }
}
