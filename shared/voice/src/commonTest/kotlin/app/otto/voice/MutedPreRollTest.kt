package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest

class MutedPreRollTest {
    private val beforeMute = List(20) { AudioWindow(shortArrayOf(1), TimeSource.Monotonic.markNow()) }
    private val afterUnmute = List(20) { AudioWindow(shortArrayOf(2), TimeSource.Monotonic.markNow()) }

    private val mutedMidCall = Microphone {
        flow {
            beforeMute.forEach {
                delay(AudioWindow.MS.toLong())
                emit(it)
            }
            delay(2_000)
            afterUnmute.forEach {
                delay(AudioWindow.MS.toLong())
                emit(it)
            }
        }
    }

    @Test
    fun audioHeardBeforeAMuteNeverJoinsTheFirstTurnAfterIt() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val speechToText = FakeSpeechToText(clock)
        val turns = ScriptedTurns(
            50L to TurnEvent.UserStarted(),
            200L to TurnEvent.UserFinished(TurnEndReason.Early),
            700L to TurnEvent.MicCut,
            2_700L to TurnEvent.UserStarted(),
            3_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        CallCoordinator(
            mutedMidCall,
            turns,
            speechToText,
            FakeAnswerer(clock, listOf("You have one code.")),
            FakeSpeechOut(clock),
            FakeMemory(),
            TurnTimer(testScheduler.timeSource, RecordedMarks()),
        ).call()
        val sentBeforeMute = speechToText.sent.filter { window -> beforeMute.any { it === window } }
        assertEquals(beforeMute.take(6), sentBeforeMute)
    }
}
