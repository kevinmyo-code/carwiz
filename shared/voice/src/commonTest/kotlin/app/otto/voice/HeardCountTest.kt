package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class HeardCountTest {
    private val catalyst = CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val freezeFrame = ModelEvent.ToolCall(OttoTool.ReadFreezeFrame.toolName, emptyMap())
    private val namedThenChecked = listOf(ModelEvent.Text(NAMED), freezeFrame)
    private val anythingElse = listOf(ModelEvent.Text("Anything else?"))

    private fun TestScope.spokenParts(rounds: List<List<ModelEvent>>) = OttoCallParts(
        this,
        AudioMode.Speaker,
        tools = FakeCarTools(mapOf(freezeFrame.name to "No freeze frame."), snapshot = gtiWithACatalystCode),
        rounds = rounds,
        firstTokenMs = listOf(350, 1_000),
    )

    private class SpokenCall(scope: TestScope, turns: TurnDetection, rounds: List<List<ModelEvent>>, heard: List<String> = listOf("Any codes on my car?")) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val timer = TurnTimer(scope.testScheduler.timeSource, RecordedMarks())
        val cards = CallCards()
        val speechToText = FakeSpeechToText(clock, heard = heard)
        val model = FakeLanguageModel(clock, rounds, firstTokenMs = listOf(350, 1_000))
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(9_000)),
            turns,
            speechToText,
            ModelAndTools(
                model,
                FakeCarTools(mapOf(OttoTool.ReadFreezeFrame.toolName to "No freeze frame."), snapshot = gtiWithACatalystCode),
                KnownIssues(FakeVehicleKnowledge()),
                FakeMemory(),
                timer,
                unusedConsultant,
                {},
                SaveConfirmations(Random(1)),
                unusedFeedback,
                { TimeZone.UTC },
                cards = cards,
            ),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )
    }

    private fun TestScope.cardsAt(atMs: Long, deck: () -> CardDeck): List<List<CallCard>> {
        val seen = mutableListOf<List<CallCard>>()
        launch {
            delay(atMs - testScheduler.currentTime)
            seen += deck().cards
        }
        return seen
    }

    @Test
    fun hangingUpMidReplyKeepsOnlyTheHeardWordsOnTheCardsAndTheTranscript() = runTest {
        val parts = spokenParts(listOf(listOf(ModelEvent.Text("Your coolant looks fine. "), ModelEvent.Text(NAMED))))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(700)
        calling.cancel()
        calling.join()
        assertEquals(emptyList(), parts.call.deck.value.cards)
        assertEquals("Your coolant looks fine.", parts.call.transcript.value.last().text)
    }

    @Test
    fun aRoundThatFinishesDuringAHoldFromBeforeTheModelWarmedUpShowsNoCardUntilTheResaySaysItsCode() = runTest {
        val parts = spokenParts(listOf(namedThenChecked, anythingElse))
        val calling = launch { parts.call.run() }
        delay(300)
        parts.call.type("Any codes?")
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        val whileHeld = cardsAt(1_800) { parts.call.deck.value }
        delay(2_000)
        parts.holds.value = CallHold.Released
        delay(3_000)
        calling.cancel()
        assertEquals(listOf(emptyList<CallCard>()), whileHeld)
        assertEquals(listOf<CallCard>(catalyst), parts.call.deck.value.cards)
    }

    @Test
    fun aHoldBeforeARoundsCodeIsHeardTakesAwayItsCardWhileLaterRoundsFinish() = runTest {
        val parts = spokenParts(listOf(namedThenChecked, anythingElse))
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(500)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        val whileHeld = cardsAt(4_000) { parts.call.deck.value }
        delay(2_000)
        calling.cancel()
        assertEquals(listOf(emptyList<CallCard>()), whileHeld)
    }

    @Test
    fun aBargeInWaitingForWordsShowsNoCardForTheSentenceItStopped() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            3_400L to TurnEvent.BargeIn,
            3_400L to TurnEvent.UserStarted(),
        )
        val call = SpokenCall(this, turns, listOf(listOf(ModelEvent.Text("Your coolant looks fine. "), ModelEvent.Text(NAMED), freezeFrame), anythingElse))
        val whileHeld = cardsAt(3_500) { call.cards.deck.value }
        launch {
            delay(3_800)
            call.speechToText.heardSoFar.emit("Wait")
        }
        call.coordinator.call()
        assertEquals(listOf(emptyList<CallCard>()), whileHeld)
    }

    @Test
    fun aBargeInThatHearsNoWordsLeavesTheWholeReplyInTheHistory() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            3_400L to TurnEvent.BargeIn,
            3_400L to TurnEvent.UserStarted(),
            3_600L to TurnEvent.UserFinished(TurnEndReason.Early),
            7_000L to TurnEvent.UserStarted(),
            7_500L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val replyAndCheck = listOf(ModelEvent.Text("Your coolant looks fine. "), ModelEvent.Text(NAMED), freezeFrame)
        val call = SpokenCall(this, turns, listOf(replyAndCheck, anythingElse, anythingElse), heard = listOf("Any codes on my car?", "", "Is it safe?"))
        call.coordinator.call()
        val said = call.model.asked.last().conversation.dropWhile { it != ModelMessage.UserSaid("Any codes on my car?") }.filterIsInstance<ModelMessage.OttoSaid>()
        assertEquals(listOf(ModelMessage.OttoSaid("Your coolant looks fine. $NAMED"), ModelMessage.OttoSaid("Anything else?")), said)
    }

    @Test
    fun inChatOnlyAHoldAfterAFinishedReplyDoesNotSayItAgain() = runTest {
        val parts = OttoCallParts(this, AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(1_000)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(1_000)
        parts.holds.value = CallHold.Released
        delay(2_000)
        calling.cancel()
        assertTrue(parts.log.none { it.startsWith("resume_resay") }, "log ${parts.log}")
    }

    private companion object {
        const val NAMED = "Your GTI has P0420 stored."
    }
}
