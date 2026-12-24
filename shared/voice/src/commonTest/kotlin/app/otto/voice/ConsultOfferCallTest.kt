package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ConsultOfferCallTest {
    private val consult = ModelEvent.ToolCall("consult", mapOf("question" to "Why does it idle rough?"))

    private class Call(scope: TestScope, turns: List<Pair<Long, TurnEvent>>, heard: List<String>, rounds: List<List<ModelEvent>>, firstAudioMs: List<Long> = listOf(250), audioMs: Long = 500) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val timer = TurnTimer(scope.testScheduler.timeSource, RecordedMarks())
        val consultant = FakeConsultant(takesMs = 3_000)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(30_000)),
            ScriptedTurns(*turns.toTypedArray()),
            FakeSpeechToText(clock, heard = heard),
            ModelAndTools(FakeLanguageModel(clock, rounds), FakeCarTools(mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live"), snapshot = civicWithTwoCodes, adapter = obdLinkConnected), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, consultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(FakeTextToSpeech(clock, firstAudioMs = firstAudioMs), FakeSpeaker(clock, audioMs), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )
    }

    private val firstTurn = listOf(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    private fun yeahAt(ms: Long, bargeIn: Boolean) =
        listOfNotNull(if (bargeIn) ms to TurnEvent.BargeIn else null, ms + 100 to TurnEvent.UserStarted(), ms + 600 to TurnEvent.UserFinished(TurnEndReason.Early))

    @Test
    fun anOfferAfterOttoSpokeIsNotMadeSoABargeInYeahRunsNoConsult() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(2_900, bargeIn = true),
            listOf("What's wrong with it?", "Yeah."),
            listOf(listOf(ModelEvent.Text("Has it been idling rough? "), consult), listOf(consult), listOf(ModelEvent.Text("Tell me more.")), listOf(consult)),
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferCutOffByABargeInIsVoidedSoTheYeahRunsNoConsult() = runTest {
        val call = Call(this, firstTurn + yeahAt(3_000, bargeIn = true), listOf("What's wrong with it?", "Yeah."), listOf(listOf(consult), listOf(consult)))
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferCutOffBetweenItsSentencesIsVoidedSoTheYeahRunsNoConsult() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(3_300, bargeIn = false),
            listOf("What's wrong with it?", "Yeah."),
            listOf(listOf(consult), listOf(consult)),
            firstAudioMs = listOf(250, 900, 900),
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferCutOffByATypedYeahIsVoidedSoNoConsultRuns() = runTest {
        val call = Call(this, firstTurn, listOf("What's wrong with it?"), listOf(listOf(consult), listOf(consult)))
        launch {
            delay(3_000)
            call.coordinator.type("Yeah.")
        }
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferWhoseSpeechFailedIsVoidedSoTheYeahRunsNoConsult() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(15_000, bargeIn = false),
            listOf("What's wrong with it?", "Yeah."),
            listOf(listOf(consult), listOf(consult)),
            firstAudioMs = listOf(60_000, 250),
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferStillPlayingAfterTheReplyEndedIsVoidedWhenTheUserTalksOverIt() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(6_000, bargeIn = false),
            listOf("What's wrong with it?", "Yeah."),
            listOf(listOf(consult), listOf(consult)),
            audioMs = 3_000,
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferInOttosOwnWordsCutOffByABargeInIsVoidedSoTheYeahRunsNoConsult() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(3_000, bargeIn = true),
            listOf("What's wrong with it?", "Yeah."),
            listOf(listOf(ModelEvent.Text("Want me to take a deeper look?")), listOf(consult)),
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.consultant.asked)
    }

    @Test
    fun anOfferInOttosOwnWordsHeardToTheEndAndAYesRunsOneConsult() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(8_000, bargeIn = false),
            listOf("What's wrong with it?", "Yes."),
            listOf(listOf(ModelEvent.Text("Want me to take a deeper look?")), listOf(consult), listOf(ModelEvent.Text("I think it is the injector."))),
        )
        call.coordinator.call()
        assertEquals(1, call.consultant.asked.size)
    }

    @Test
    fun anOfferHeardToTheEndAndAYesRunsOneConsult() = runTest {
        val call = Call(
            this,
            firstTurn + yeahAt(8_000, bargeIn = false),
            listOf("What's wrong with it?", "Yes."),
            listOf(listOf(consult), listOf(consult), listOf(ModelEvent.Text("I think it is the injector."))),
        )
        call.coordinator.call()
        assertEquals(1, call.consultant.asked.size)
    }
}
