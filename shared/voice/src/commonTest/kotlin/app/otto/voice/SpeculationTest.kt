package app.otto.voice

import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class SpeculationTest {
    private val marks = RecordedMarks()
    private val clearCodes = ModelEvent.ToolCall("reset_light", emptyMap())
    private val final = ModelMessage.UserSaid("Any codes on my car?")

    private fun TestScope.timer() = TurnTimer(testScheduler.timeSource, marks).apply { turnEnded(TurnEndReason.Early, 300.milliseconds) }

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun aGuessThatMatchesTheFinalWordsIsKeptAndItsFirstTokenComesWithoutASecondRequest() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val model = model(listOf(ModelEvent.Text("You have one code.")))
        val answerer = ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("any codes on my car"))
        delay(200)
        val heardAtMs = answerer.answer(final, speculation).map { clock.nowMs }.toList()
        assertEquals(listOf(350L), heardAtMs)
        assertEquals(1, model.asked.size)
        assertEquals(
            listOf(TurnMark.SpeculationStart(0.milliseconds, 300.milliseconds, "any codes on my car".length), TurnMark.SpeculationKept(200.milliseconds)),
            marks.marks.filter { it is TurnMark.SpeculationStart || it is TurnMark.SpeculationKept },
        )
    }

    @Test
    fun aKeptGuessWhoseFirstTokenCameBeforeTheFinalWordsSavedOnlyTheModelsWait() = runTest {
        val answerer = ModelAndTools(model(listOf(ModelEvent.Text("You have one code."))), FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("Any codes on my car"))
        delay(500)
        answerer.answer(final, speculation).words()
        assertEquals(listOf(TurnMark.SpeculationKept(350.milliseconds)), marks.all<TurnMark.SpeculationKept>())
    }

    @Test
    fun aKeptGuessLogsItsOwnStartAndNoSecondModelRequestInAnyRound() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val answerer = ModelAndTools(model, FakeCarTools(mapOf("reset_light" to "cleared")), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("clear my codes"))
        delay(400)
        answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).words()
        assertEquals(1, marks.all<TurnMark.SpeculationStart>().size)
        assertEquals(emptyList(), marks.all<TurnMark.ModelRequest>())
    }

    @Test
    fun aDiscardedGuessLogsOneModelRequestForTheFreshRequest() = runTest {
        val answerer = ModelAndTools(echo(), FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("Any codes"))
        delay(200)
        answerer.answer(final, speculation).words()
        assertEquals(listOf(TurnMark.ModelRequest(200.milliseconds)), marks.all<TurnMark.ModelRequest>())
    }

    @Test
    fun aKeptGuessPutsTheFinalWordsInTheConversation() = runTest {
        val model = model(listOf(ModelEvent.Text("You have one code.")), listOf(ModelEvent.Text("It is the catalyst.")))
        val answerer = ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        answerer.answer(final, answerer.speculate(this, ModelMessage.UserSaid("any codes on my car"))).words()
        answerer.answer(ModelMessage.UserSaid("What is it?")).words()
        assertEquals(listOf(final, ModelMessage.OttoSaid("You have one code."), ModelMessage.UserSaid("What is it?")), model.asked.last().conversation)
    }

    @Test
    fun aGuessThatDiffersFromTheFinalWordsIsNeverSpokenAndTheFinalWordsAreAskedAfresh() = runTest {
        val model = echo()
        val answerer = ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("Any codes"))
        delay(200)
        val said = answerer.answer(final, speculation).words()
        assertEquals(listOf("You asked: Any codes on my car?"), said)
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(emptyList(), marks.all<TurnMark.SpeculationKept>())
    }

    @Test
    fun aGuessAskedWithOlderLiveValuesStillMatchesSoChangingValuesNeverDiscardIt() = runTest {
        val model = model(listOf(ModelEvent.Text("You have one code.")))
        val idle = LiveBlock.of(LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(engineSpeed(9 to 790.0))))
        val revving = LiveBlock.of(LiveWindow(secondsIn(11), LiveState.Sampling(emptyList()), listOf(engineSpeed(11 to 3100.0))))
        val state = BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)
        val asked = ModelRequest(CarSnapshot.NoCar, OttoBrief.compose(state), issuesNotLookedUp, Units.UsCustomary, listOf(final), idle, ToolOffer.of(state, listOf(final)))
        val speculation = Speculation.start(this, model, final, idle, timer()) { asked }
        delay(200)
        val kept = speculation.take(asked.copy(live = revving))
        assertEquals(listOf(ModelEvent.Text("You have one code.")), kept?.toList())
        assertEquals(emptyList(), marks.all<TurnMark.SpeculationDiscarded>())
    }

    @Test
    fun aGuessThatLostTheFinalWordsMinusSignIsAnsweredAfresh() = runTest {
        val answerer = ModelAndTools(echo(), FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("is a trim of 5 percent bad"))
        delay(100)
        val said = answerer.answer(ModelMessage.UserSaid("Is a trim of -5 percent bad?"), speculation).words()
        assertEquals(listOf("You asked: Is a trim of -5 percent bad?"), said)
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), marks.all<TurnMark.SpeculationDiscarded>())
    }

    @Test
    fun aGuessWithTheSameMinusSignAndADifferentHyphenIsKept() = runTest {
        val answerer = ModelAndTools(echo(), FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("is a short-term trim of -5 bad"))
        delay(100)
        answerer.answer(ModelMessage.UserSaid("Is a short term trim of -5 bad?"), speculation).words()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
    }

    @Test
    fun aGuessWithATypographicMinusSignMatchesTheSameNumberWithAHyphenMinus() = runTest {
        val answerer = ModelAndTools(echo(), FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("is a trim of \u22125 bad"))
        delay(100)
        answerer.answer(ModelMessage.UserSaid("Is a trim of -5 bad?"), speculation).words()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
    }

    @Test
    fun aScanThatLandsBetweenTheGuessAndTheFinalWordsIsAnsweredAfresh() = runTest {
        val tools = FakeCarTools()
        val answerer = ModelAndTools(echo(), tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("any codes on my car"))
        tools.snapshot = gtiWithACatalystCode
        delay(100)
        answerer.answer(final, speculation).words()
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), marks.all<TurnMark.SpeculationDiscarded>())
    }

    @Test
    fun aGuessOnAScannedCarIsKeptWhenOnlyTheSnapshotsClockMoved() = runTest {
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        val answerer = ModelAndTools(echo(), tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("any codes on my car"))
        tools.snapshot = gtiWithACatalystCode.copy(asOf = gtiWithACatalystCode.asOf + 1.seconds)
        delay(100)
        answerer.answer(final, speculation).words()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
    }

    @Test
    fun aToolCallInAGuessThatLostRunsOnlyOnceFromTheFreshRequest() = runTest {
        val model = model(listOf(clearCodes), listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("Clear my"))
        delay(400)
        val said = answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).words()
        assertEquals(listOf("Done."), said)
        assertEquals(listOf(clearCodes), tools.ran)
    }

    @Test
    fun aToolCallInAKeptGuessRunsOnce() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("clear my codes"))
        delay(400)
        answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).words()
        assertEquals(listOf(clearCodes), tools.ran)
        assertEquals(2, model.asked.size)
    }

    @Test
    fun aKeptGuessWithTwoToolCallsSendsBothCallsAndThenBothAnswers() = runTest {
        val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Cleared P0420.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("clear my codes"))
        delay(400)
        answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).words()
        assertEquals(listOf(readCodes, clearCodes), tools.ran)
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
                ModelMessage.ToolAnswered("reset_light", "cleared"),
            ),
            model.asked.last().conversation,
        )
        assertEquals(2, model.asked.size)
    }

    @Test
    fun aGuessAfterATurnCutOffBetweenItsTwoToolsIsKept() = runTest {
        val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"), takesMsFor = mapOf("read_codes" to 5_000L, "reset_light" to 9_000L))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val answering = launch { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).words() }
        delay(7_000)
        answering.cancel()
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("hello"))
        delay(400)
        assertEquals(listOf("Hi."), answerer.answer(ModelMessage.UserSaid("Hello"), speculation).words())
        assertEquals(emptyList(), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
                ModelMessage.ToolAnswered("reset_light", OttoBrief.TOOL_GAVE_NO_ANSWER),
                ModelMessage.UserSaid("hello"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aKeptGuessThatKeepsCallingToolsStillGetsItsLastRoundWithoutTools() = runTest {
        val model = model(listOf(clearCodes), listOf(clearCodes), listOf(ModelEvent.Text("Both cleared.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("clear my codes"))
        delay(400)
        val said = answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).words()
        assertEquals(listOf("Both cleared."), said)
        assertEquals(ModelAndTools.MAX_ROUNDS - 1, tools.ran.size)
        assertEquals(listOf(true, true, false), model.asked.map { it.toolsAllowed })
    }

    @Test
    fun aGuessThatFailedBeforeTheFinalWordsGivesWayToAFreshRequest() = runTest {
        val model = echo(failFirst = true)
        val answerer = ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("any codes on my car"))
        delay(400)
        assertEquals(listOf("You asked: Any codes on my car?"), answerer.answer(final, speculation).words())
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Failed)), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(emptyList(), marks.all<TurnMark.VendorFailed>())
    }

    @Test
    fun aGuessDroppedBeforeTheFinalWordsIsMarkedUnused() = runTest {
        val model = model(listOf(ModelEvent.Text("You "), ModelEvent.Text("have one code.")))
        val answerer = ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer(), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("any codes"))
        delay(100)
        speculation.discard(SpeculationLoss.Unused)
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Unused)), marks.all<TurnMark.SpeculationDiscarded>())
    }

    @Test
    fun aCallWhoseLastInterimMissedWordsSpeaksOnlyTheReplyToTheFinalWords() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val speechOut = FakeSpeechOut(clock)
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(3_200)),
            ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early)),
            FakeSpeechToText(clock, interims = listOf("Any codes")),
            ModelAndTools(echo(), FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            speechOut,
            timer,
        )
        coordinator.call()
        assertEquals(listOf("You asked: Any codes on my car?"), speechOut.spoken)
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), marks.all<TurnMark.SpeculationDiscarded>())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aGuessWhoseReplyIsCancelledBeforeItStartsStopsItsStream() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val model = SlowModel { testScheduler.currentTime }
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(3_200)),
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                2_000L to TurnEvent.UserStarted(),
            ),
            FakeSpeechToText(clock, interims = listOf("Any codes")),
            ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            FakeSpeechOut(clock),
            timer,
        )
        coordinator.call()
        assertEquals(1, model.started)
        assertEquals(0, model.finished)
        assertEquals(listOf(2_000L), model.stoppedAt)
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Unused)), marks.all<TurnMark.SpeculationDiscarded>())
    }

    private fun echo(failFirst: Boolean = false) = object : LanguageModel {
        private var streams = 0

        override suspend fun warmUp() = Unit

        override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
            val failing = failFirst && streams++ == 0
            delay(300)
            if (failing) throw IllegalStateException("the model refused")
            val asked = request.conversation.last() as ModelMessage.UserSaid
            emit(ModelEvent.Text("You asked: ${asked.text}"))
        }
    }

    private class SlowModel(private val now: () -> Long) : LanguageModel {
        var started = 0
            private set
        var finished = 0
            private set
        val stoppedAt = mutableListOf<Long>()

        override suspend fun warmUp() = Unit

        override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
            started++
            try {
                delay(60_000)
            } catch (stopped: CancellationException) {
                stoppedAt += now()
                throw stopped
            }
            finished++
            emit(ModelEvent.Text("You have one code."))
        }
    }
}
