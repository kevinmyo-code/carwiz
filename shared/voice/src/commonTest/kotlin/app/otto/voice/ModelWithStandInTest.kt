package app.otto.voice

import app.otto.model.Units
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ModelWithStandInTest {
    private class LostConnection : Exception("the connection was lost")

    private val lines = mutableListOf<String>()
    private val stops = mutableListOf<AccountStop>()
    private val state = BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)
    private val start = PromptStart.of(state, emptyList())
    private val firstWords = listOf(ModelEvent.Text("From "), ModelEvent.Text("the first."), ModelEvent.Finished(ModelFinish.Stop))
    private val standInWords = listOf(
        ModelEvent.Text("From "),
        ModelEvent.Text("the stand-in."),
        ModelEvent.ToolCallStarted,
        ModelEvent.ToolCall("read_codes", emptyMap()),
        ModelEvent.Finished(ModelFinish.Stop),
    )
    private val standIn = ScriptedModel { say(standInWords) }

    private fun asking(words: String): ModelRequest {
        val said = listOf(ModelMessage.UserSaid(words))
        val live = LiveBlock("Live data is not available.", null, LiveState.NoAdapter)
        return ModelRequest(CarSnapshot.NoCar, start.brief, issuesNotLookedUp, Units.UsCustomary, said, live, start.tools)
    }

    private val request = asking("Any codes?")
    private val nextRequest = asking("What does it mean?")

    private suspend fun FlowCollector<ModelEvent>.say(events: List<ModelEvent>) = events.forEach { emit(it) }

    private fun away(why: String, until: ModelAway.Until): Nothing = throw ModelAway(why, until)

    private fun model(first: LanguageModel, standIn: LanguageModel = this.standIn) = ModelWithStandIn(first, standIn, { stops += it }, { lines += it })

    private suspend fun LanguageModel.answers(request: ModelRequest) = stream(request).toList()

    @Test
    fun aHealthyFirstModelDoesAllTheWorkAlone() = runTest {
        val first = ScriptedModel { say(firstWords) }
        val model = model(first)

        model.warmUp()
        model.prime(start)
        assertEquals(firstWords, model.answers(request))
        assertEquals(firstWords, model.answers(nextRequest))

        assertEquals(listOf(request, nextRequest), first.asked)
        assertEquals(1, first.warmUps)
        assertEquals(listOf(start), first.primed)
        assertEquals(emptyList(), standIn.asked)
        assertEquals(0, standIn.warmUps)
        assertEquals(emptyList(), standIn.primed)
        assertEquals(emptyList(), lines)
    }

    @Test
    fun aModelAwayForOneReplyIsReplacedInThatReplyAndAskedAgainForTheNext() = runTest {
        val first = ScriptedModel { nth -> if (nth == 1) away("status_529", ModelAway.Until.ThisReply) else say(firstWords) }
        val model = model(first)

        assertEquals(standInWords, model.answers(request))
        model.prime(start)
        assertEquals(firstWords, model.answers(nextRequest))

        assertEquals(listOf(request), standIn.asked)
        assertEquals(listOf(request, nextRequest), first.asked)
        assertEquals(listOf(start), first.primed)
        assertEquals(emptyList(), standIn.primed)
        assertEquals(listOf("model_stand_in why=status_529 for=reply"), lines)
    }

    @Test
    fun eachReplyThatTurnsToTheStandInWritesItsOwnLine() = runTest {
        val model = model(ScriptedModel { nth -> away(if (nth == 1) "status_529" else "overloaded_error", ModelAway.Until.ThisReply) })

        model.answers(request)
        model.answers(nextRequest)

        assertEquals(listOf("model_stand_in why=status_529 for=reply", "model_stand_in why=overloaded_error for=reply"), lines)
    }

    @Test
    fun aModelAwayForTheCallLeavesTheRestOfTheCallToTheStandIn() = runTest {
        val first = ScriptedModel { away("status_429", ModelAway.Until.TheCall) }
        val model = model(first)

        assertEquals(standInWords, model.answers(request))
        assertEquals(standInWords, model.answers(nextRequest))
        model.prime(start)
        model.warmUp()

        assertEquals(listOf(request, nextRequest), standIn.asked)
        assertEquals(listOf(request), first.asked)
        assertEquals(0, first.warmUps)
        assertEquals(emptyList(), first.primed)
        assertEquals(1, standIn.warmUps)
        assertEquals(listOf(start), standIn.primed)
        assertEquals(listOf("model_stand_in why=status_429 for=call"), lines)
    }

    @Test
    fun aModelWhoseAccountIsOutOfCreditsIsReportedOnceInACallThatTheStandInCarriesOn() = runTest {
        val model = model(ScriptedModel { throw ModelAway("status_402", ModelAway.Until.TheCall, stop = AccountStop.AnthropicCredits) })

        assertEquals(standInWords, model.answers(request))
        assertEquals(standInWords, model.answers(nextRequest))

        assertEquals(listOf(AccountStop.AnthropicCredits), stops)
    }

    @Test
    fun aModelAwayForAnyOtherReasonReportsNoAccount() = runTest {
        model(ScriptedModel { away("status_429", ModelAway.Until.TheCall) }).answers(request)

        assertEquals(emptyList(), stops)
    }

    @Test
    fun aSilentModelIsCutOffAfterThePatienceAndReplacedForTheCall() = runTest {
        val first = ScriptedModel { awaitCancellation() }
        val model = model(first)

        assertEquals(standInWords, model.answers(request))
        assertEquals(3_000L, currentTime)
        assertEquals(1, first.cut)

        assertEquals(standInWords, model.answers(nextRequest))
        assertEquals(3_000L, currentTime)
        assertEquals(listOf(request), first.asked)
        assertEquals(listOf("model_stand_in why=slow for=call"), lines)
    }

    @Test
    fun aSilentModelThatBreaksWhenItIsCutOffStillCountsAsSlow() = runTest {
        val model = model(ScriptedModel { breaksWhenStopped() })

        assertEquals(standInWords, model.answers(request))

        assertEquals(listOf("model_stand_in why=slow for=call"), lines)
    }

    @Test
    fun aModelThatBeginsJustInTimeMayPauseAsLongAsItLikesAfterThat() = runTest {
        val first = ScriptedModel {
            delay(3.seconds - 1.milliseconds)
            emit(firstWords[0])
            delay(1.minutes)
            emit(firstWords[1])
            delay(1.minutes)
            emit(firstWords[2])
        }

        assertEquals(firstWords, model(first).answers(request))

        assertEquals(emptyList(), standIn.asked)
        assertEquals(emptyList(), lines)
    }

    @Test
    fun whenTheStandInFailsTooItsFailureIsTheAnswerAndTheFirstModelIsAskedAgain() = runTest {
        val first = ScriptedModel { nth -> if (nth == 1) away("status_401", ModelAway.Until.TheCall) else say(firstWords) }
        val broken = ScriptedModel { throw LostConnection() }
        val model = model(first, broken)

        assertFailsWith<LostConnection> { model.answers(request) }
        assertEquals(firstWords, model.answers(nextRequest))

        assertEquals(1, broken.asked.size)
        assertEquals(listOf("model_stand_in why=status_401 for=call"), lines)
    }

    @Test
    fun aFailureAfterTheFirstEventReachesTheCallerAndNobodyElseIsAsked() = runTest {
        for (failure in listOf(LostConnection(), ModelAway("broken", ModelAway.Until.TheCall))) {
            val heard = mutableListOf<ModelEvent>()
            val first = ScriptedModel {
                emit(firstWords[0])
                emit(firstWords[1])
                throw failure
            }

            val reached = assertFailsWith<Exception> { model(first).stream(request).collect { heard += it } }

            assertEquals(failure::class to failure.message, reached::class to reached.message)
            assertEquals(firstWords.take(2), heard)
        }
        assertEquals(emptyList(), standIn.asked)
        assertEquals(emptyList(), lines)
    }

    @Test
    fun aFailureThatIsNotTheModelBeingAwayReachesTheCaller() = runTest {
        val limit = DailyLimitReached(limit = UsageLimit.ThisMonthsSpend)
        val refused = AccountRefused(AccountStop.AppUnconfirmed, LostConnection())

        assertEquals(UsageLimit.ThisMonthsSpend, assertFailsWith<DailyLimitReached> { model(ScriptedModel { throw limit }).answers(request) }.limit)
        assertEquals(AccountStop.AppUnconfirmed, assertFailsWith<AccountRefused> { model(ScriptedModel { throw refused }).answers(request) }.stop)
        assertFailsWith<LostConnection> { model(ScriptedModel { throw LostConnection() }).answers(request) }
        assertFailsWith<LostConnection> { model(ScriptedModel(warmUp = { throw LostConnection() }) { say(firstWords) }).warmUp() }

        assertEquals(emptyList(), standIn.asked)
        assertEquals(0, standIn.warmUps)
        assertEquals(emptyList(), lines)
    }

    @Test
    fun aCallerThatStopsWhileTheFirstModelIsAskedStopsItAndAsksNobodyElse() = runTest {
        for (first in listOf(ScriptedModel { awaitCancellation() }, ScriptedModel { breaksWhenStopped() })) {
            val asking = launch { model(first).answers(request) }
            advanceTimeBy(1.seconds)
            asking.cancel()
            asking.join()

            assertEquals(1, first.asked.size)
        }
        advanceTimeBy(1.minutes)
        assertEquals(emptyList(), standIn.asked)
        assertEquals(emptyList(), lines)
    }

    @Test
    fun aCallerThatStopsMidReplyCutsWhicheverModelIsAnswering() = runTest {
        val talking: suspend FlowCollector<ModelEvent>.(Int) -> Unit = {
            emit(firstWords[0])
            awaitCancellation()
        }
        val answering = ScriptedModel(reply = talking)
        val replacing = ScriptedModel(reply = talking)
        val endings = mutableListOf<Throwable>()

        for (model in listOf(model(answering, standIn), model(ScriptedModel { away("no_token", ModelAway.Until.TheCall) }, replacing))) {
            val asking = launch {
                try {
                    model.answers(request)
                } catch (stopped: Throwable) {
                    endings += stopped
                    throw stopped
                }
            }
            advanceTimeBy(10.seconds)
            asking.cancel()
            asking.join()
        }

        assertEquals(1 to 1, answering.cut to replacing.cut)
        assertEquals(listOf(true, true), endings.map { it is CancellationException })
        assertEquals(emptyList(), standIn.asked)
    }

    @Test
    fun aWarmUpWithTheFirstModelAwayForTheCallHandsTheCallToTheStandIn() = runTest {
        val first = ScriptedModel(warmUp = { away("no_token", ModelAway.Until.TheCall) }) { say(firstWords) }
        val model = model(first)

        model.warmUp()
        model.prime(start)
        assertEquals(standInWords, model.answers(request))

        assertEquals(1, standIn.warmUps)
        assertEquals(listOf(start), standIn.primed)
        assertEquals(emptyList(), first.asked)
        assertEquals(listOf("model_stand_in why=no_token for=call"), lines)
    }

    @Test
    fun aWarmUpWithTheFirstModelAwayForNowStillLeavesItTheNextReply() = runTest {
        val model = model(ScriptedModel(warmUp = { away("broken", ModelAway.Until.ThisReply) }) { say(firstWords) })

        model.warmUp()
        assertEquals(firstWords, model.answers(request))

        assertEquals(1, standIn.warmUps)
        assertEquals(listOf("model_stand_in why=broken for=reply"), lines)
    }

    @Test
    fun aWarmUpThatFailsOnBothModelsLeavesTheNextReplyToTheFirst() = runTest {
        val first = ScriptedModel(warmUp = { away("no_token", ModelAway.Until.TheCall) }) { say(firstWords) }
        val model = model(first, ScriptedModel(warmUp = { throw LostConnection() }) { say(standInWords) })

        assertFailsWith<LostConnection> { model.warmUp() }

        assertEquals(firstWords, model.answers(request))
    }

    @Test
    fun aFailedPrimeLeavesTheReplyToTheFirstModel() = runTest {
        val first = ScriptedModel(prime = { away("status_429", ModelAway.Until.TheCall) }) { say(firstWords) }
        val model = model(first)

        assertEquals("status_429", assertFailsWith<ModelAway> { model.prime(start) }.why)
        assertEquals(firstWords, model.answers(request))

        assertEquals(emptyList(), standIn.primed)
        assertEquals(emptyList(), standIn.asked)
        assertEquals(emptyList(), lines)
    }

    @Test
    fun aGuessAndAnAnswerCutOffTogetherWriteNothingOnceTheStandInHoldsTheCall() = runTest {
        val first = ScriptedModel { nth ->
            delay((nth * 100).milliseconds)
            away("status_429", ModelAway.Until.TheCall)
        }
        val model = model(first)

        val guess = launch { assertEquals(standInWords, model.answers(request)) }
        val answer = launch { assertEquals(standInWords, model.answers(nextRequest)) }
        guess.join()
        answer.join()

        assertEquals(listOf("model_stand_in why=status_429 for=call"), lines)
    }

    private suspend fun breaksWhenStopped(): Nothing = try {
        awaitCancellation()
    } catch (stopped: CancellationException) {
        throw ModelAway("broken", ModelAway.Until.ThisReply, stopped)
    }
}
