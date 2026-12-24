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

internal class ShownWhileOttoTalksTest {
    private data class Seen(val atMs: Long, val state: CallState, val heard: Boolean)

    private class Call(
        scope: TestScope,
        turns: TurnDetection,
        perPieceMs: Long,
        audioMs: Long,
        guard: CallGuard? = null,
        lastsMs: Int = 12_000,
    ) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val timer = TurnTimer(scope.testScheduler.timeSource, RecordedMarks())
        private val speaker = FakeSpeaker(clock, audioMs)
        private val coordinator = CallCoordinator(
            ScriptedVoice(quiet(lastsMs)),
            turns,
            FakeSpeechToText(clock, heard = listOf("Any codes on my car?")),
            FakeAnswerer(clock, listOf("You have one code. ", "It is P0420."), perPieceMs = perPieceMs),
            SentenceSpeech(FakeTextToSpeech(clock), speaker, ClipPicker(FakeClipLibrary.withoutAcks, Random(1)), timer),
            timer,
            guard = guard,
        )
        private val seen = mutableListOf<Seen>()
        private val watching = scope.launch {
            while (true) {
                delay(SAMPLE_MS)
                seen += Seen(clock.nowMs, coordinator.state.value, speaker.playing)
            }
        }

        suspend fun seen(): List<Seen> {
            coordinator.call()
            watching.cancel()
            return seen.filterNot { it.state.over }
        }
    }

    @Test
    fun theCallNeverSaysListeningWhileOttoIsHeard() = runTest {
        val seen = Call(this, aTurn, perPieceMs = 50, audioMs = 2_500).seen()
        assertEquals(emptyList(), seen.filter { it.heard && it.state == CallState.Listening })
    }

    @Test
    fun theCallSaysListeningOnceOttoIsQuiet() = runTest {
        val seen = Call(this, aTurn, perPieceMs = 50, audioMs = 2_500).seen()
        val quietFrom = seen.last { it.heard }.atMs
        assertEquals(setOf(CallState.Listening), seen.filter { it.atMs > quietFrom + SAMPLE_MS }.map { it.state }.toSet())
    }

    @Test
    fun aLongWaitInsideAnAnswerSaysThinkingAndThenTalkingAgain() = runTest {
        val seen = Call(this, aTurn, perPieceMs = 3_000, audioMs = 1_000).seen()
        val answer = seen.answer().map { it.state }.runs()
        assertEquals(listOf(CallState.Thinking, CallState.Speaking, CallState.Thinking, CallState.Speaking, CallState.Listening), answer)
    }

    @Test
    fun aShortBreathInsideAnAnswerStillSaysTalking() = runTest {
        val seen = Call(this, aTurn, perPieceMs = 1_250, audioMs = 1_000).seen()
        val answer = seen.answer()
        assertTrue(answer.dropWhile { !it.heard }.dropWhile { it.heard }.any { it.heard }, "the answer has a breath")
        assertEquals(listOf(CallState.Thinking, CallState.Speaking, CallState.Listening), answer.map { it.state }.runs())
    }

    @Test
    fun whenTheUserStopsOttoTheCallSaysListeningAtOnce() = runTest {
        val cutsIn = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            4_000L to TurnEvent.UserStarted(),
            4_300L to TurnEvent.BargeIn,
            6_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val seen = Call(this, cutsIn, perPieceMs = 50, audioMs = 2_500).seen()
        assertEquals(CallState.Speaking, seen.single { it.atMs == 4_200L }.state)
        assertEquals(listOf(CallState.Listening), seen.filter { it.atMs in 4_400L..5_900L }.map { it.state }.runs())
    }

    @Test
    fun askingStillThereSaysTalkingWhileItIsHeard() = runTest {
        val guard = CallGuard(RecordedTalk(), { TimeZone.UTC })
        val seen = Call(this, ScriptedTurns(), perPieceMs = 50, audioMs = 1_000, guard = guard, lastsMs = 40_000).seen()
        val asked = seen.filter { it.atMs > 20_000 && it.heard }
        assertTrue(asked.isNotEmpty(), "Otto asked")
        assertEquals(setOf(CallState.Speaking), asked.map { it.state }.toSet())
        assertEquals(CallState.Listening, seen.last().state)
    }

    private fun List<Seen>.answer() = filter { it.atMs > 2_000 }.dropWhile { it.state == CallState.Listening }

    private fun List<CallState>.runs(): List<CallState> = filterIndexed { index, state -> index == 0 || state != this[index - 1] }

    private companion object {
        const val SAMPLE_MS = 100L
        val aTurn = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))
    }
}
