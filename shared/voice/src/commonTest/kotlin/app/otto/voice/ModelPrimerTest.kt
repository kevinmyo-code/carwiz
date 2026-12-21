package app.otto.voice

import app.otto.model.ServiceItem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ModelPrimerTest {
    private class Call(scope: TestScope, primeTakesMs: Long = 0, primeRefusal: Exception? = null, warmUpRefusal: Exception? = null) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(REPLY))), warmUpMs = WARM_UP_MS, primeTakesMs = primeTakesMs, primeRefusal = primeRefusal)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(6_000)),
            ScriptedTurns(ASKED_AT_MS to TurnEvent.UserStarted(), 4_000L to TurnEvent.UserFinished(TurnEndReason.Finished)),
            FakeSpeechToText(clock, warmUpRefusal = warmUpRefusal),
            ModelAndTools(model, FakeCarTools(snapshot = gtiWithACatalystCode), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )

        fun waits(): List<Duration> = marks.all<TurnMark.Pickup>().map { it.afterCallStart } + marks.all<TurnMark.FirstAudio>().map { it.afterLastWord }
    }

    @Test
    fun aCallLoadsTheStartOfItsPromptAsSoonAsItIsWarmAndTheFirstQuestionSharesIt() = runTest {
        val call = Call(this, primeTakesMs = 1_000)
        call.coordinator.call()
        val primed = call.model.primed.single()
        val asked = call.model.asked.first()
        assertEquals(PromptStart(asked.brief, asked.tools, asked.units), primed.start)
        assertEquals(WARM_UP_MS, primed.atMs)
        assertEquals(listOf(TurnMark.ModelPrimed(1_000.milliseconds)), call.marks.all<TurnMark.ModelPrimed>())
    }

    @Test
    fun aPromptThatLoadsSlowlyHoldsUpNeitherTheGreetingNorTheAnswerNorTheHangUp() = runTest {
        val quick = Call(this).also { it.coordinator.call() }
        val endedAtMs = quick.clock.nowMs
        val slow = Call(this, primeTakesMs = 60_000).also { it.coordinator.call() }
        assertEquals(quick.waits(), slow.waits())
        assertEquals(endedAtMs, slow.clock.nowMs)
    }

    @Test
    fun aPromptThatFailsToLoadIsLoggedAndTheCallAnswersAsBefore() = runTest {
        val call = Call(this, primeRefusal = IllegalStateException("throttled"))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ModelPrimeFailed("IllegalStateException")), call.marks.all<TurnMark.ModelPrimeFailed>())
        assertEquals(REPLY, call.coordinator.transcript.value.last().text)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aCallThatOpensWithAQuestionAsksItAtOnceAndLoadsNothingAhead() = runTest {
        val call = Call(this)
        call.coordinator.call(CallAsk.service(ServiceItem.OilChange))
        assertEquals(emptyList(), call.model.primed)
        assertTrue(call.model.asked.isNotEmpty())
    }

    @Test
    fun aCallThatNeverWarmsUpLoadsNothing() = runTest {
        val call = Call(this, warmUpRefusal = VendorFailure(VendorWait.WarmUp, IllegalStateException("no network")))
        call.coordinator.call()
        assertEquals(emptyList(), call.model.primed)
    }

    private companion object {
        const val REPLY = "You have one code."
        const val WARM_UP_MS = 900L
        const val ASKED_AT_MS = 3_000L
    }
}
