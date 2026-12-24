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

class LookingUpCallTest {
    private val consult = ModelEvent.ToolCall("consult", mapOf("question" to "Why does it not start when hot?"))
    private val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
    private val found = "I would test the purge valve first."
    private val hangUp = CallHangUp()

    private class Call(val speechOut: FakeSpeechOut, val clock: TestClock, val coordinator: CallCoordinator)

    private fun TestScope.askedForADeeperLook(takesMs: Long): Call {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val model = FakeLanguageModel(clock, listOf(listOf(consult), listOf(ModelEvent.Text("I'm on it.")), listOf(ModelEvent.Text(found))))
        val answerer = ModelAndTools(
            model, FakeCarTools(readings, snapshot = civicWithTwoCodes), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, FakeConsultant(takesMs = takesMs), {},
            SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
        )
        val turns = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val speechOut = FakeSpeechOut(clock)
        val guard = CallGuard(RecordedTalk(), { TimeZone.UTC })
        val coordinator = CallCoordinator(ScriptedVoice(quiet(150_000)), turns, FakeSpeechToText(clock, heard = listOf("Can you take a deeper look?")), answerer, speechOut, timer, guard = guard, hangUp = hangUp)
        return Call(speechOut, clock, coordinator)
    }

    @Test
    fun aQuietLineIsNotAskedStillThereWhileADeeperLookRuns() = runTest {
        val call = askedForADeeperLook(takesMs = 50_000)
        val spoken = mutableListOf<List<String>>()
        launch {
            delay(56_000)
            spoken += call.coordinator.transcript.value.map { it.text }
        }
        call.coordinator.call()
        assertTrue(spoken.single().any { found in it }, "$spoken")
        assertTrue(spoken.single().none { FakeSpeechOut.stillThere.words in it }, "$spoken")
        assertEquals(listOf<Goodbye>(Goodbye.Idle), call.speechOut.goodbyes)
        assertTrue(call.clock.nowMs > 110_000L, "the call ended at ${call.clock.nowMs} ms")
    }

    @Test
    fun theUserCanStillHangUpByVoiceWhileADeeperLookRuns() = runTest {
        val call = askedForADeeperLook(takesMs = 50_000)
        launch {
            delay(10_000)
            hangUp.ask()
        }
        call.coordinator.call()
        assertTrue(call.clock.nowMs in 10_000L..12_000L, "the call ended at ${call.clock.nowMs} ms")
    }
}
