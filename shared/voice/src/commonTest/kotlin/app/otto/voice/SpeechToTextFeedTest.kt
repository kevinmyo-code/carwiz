package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.test.runTest

class SpeechToTextFeedTest {
    private val speechToText = FakeSpeechToText(TestClock(TimeSource.Monotonic))
    private val feed = SpeechToTextFeed(speechToText, TurnTimer(TimeSource.Monotonic, RecordedMarks()))

    private fun windows(count: Int) = List(count) { AudioWindow(shortArrayOf(it.toShort()), TimeSource.Monotonic.markNow()) }

    @Test
    fun beforeTheFirstTurnStartsNothingReachesSpeechToText() = runTest {
        windows(40).forEach { feed.heard(it) }
        assertEquals(emptyList(), speechToText.sent)
    }

    @Test
    fun theFirstTurnSendsItsPreRollThenTheLiveWindows() = runTest {
        val held = windows(40)
        held.forEach { feed.heard(it) }
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        val live = AudioWindow(shortArrayOf(-1), TimeSource.Monotonic.markNow())
        feed.heard(live)
        assertEquals(held.takeLast(BargeInGate.PRE_ROLL_WINDOWS) + live, speechToText.sent)
    }

    @Test
    fun afterATurnEndsNothingReachesSpeechToTextUntilTheUserStartsAgain() = runTest {
        feed.userFinished()
        windows(40).forEach { feed.heard(it) }
        assertEquals(emptyList(), speechToText.sent)
    }

    @Test
    fun aStartSendsTheGatesWholeSpanAsPreRollThenTheLiveWindows() = runTest {
        feed.userFinished()
        val held = windows(40)
        held.forEach { feed.heard(it) }
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        val live = AudioWindow(shortArrayOf(-1), TimeSource.Monotonic.markNow())
        feed.heard(live)
        assertEquals(held.takeLast(BargeInGate.PRE_ROLL_WINDOWS) + live, speechToText.sent)
    }

    @Test
    fun aStartSoonAfterTheTurnEndedSendsOnlyWhatWasHeardSince() = runTest {
        feed.userFinished()
        val held = windows(3)
        held.forEach { feed.heard(it) }
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        assertEquals(held, speechToText.sent)
    }

    @Test
    fun whileTheUserPausesOverOttoHisEchoIsHeldBackThenSentOnceTheUserTalksOn() = runTest {
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        feed.userPaused(ottoTalks = true)
        assertEquals(1, speechToText.flushes)
        val held = windows(5)
        held.forEach { feed.heard(it) }
        assertEquals(emptyList(), speechToText.sent)
        feed.userKeptTalking()
        assertEquals(1, speechToText.moreHeard)
        val live = windows(1).single()
        feed.heard(live)
        assertEquals(held + live, speechToText.sent)
    }

    @Test
    fun whileTheUserPausesAndOttoIsQuietTheMicStaysOpen() = runTest {
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        feed.userPaused(ottoTalks = false)
        val live = windows(5)
        live.forEach { feed.heard(it) }
        assertEquals(live, speechToText.sent)
    }

    @Test
    fun windowsHeldBackWhenTheTurnEndsAreOnlyTheLeadInOfTheNextTurn() = runTest {
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        feed.userPaused(ottoTalks = true)
        val held = windows(20)
        held.forEach { feed.heard(it) }
        feed.userFinished()
        assertEquals(emptyList(), speechToText.sent)
        feed.userStarted(BargeInGate.PRE_ROLL_WINDOWS)
        val live = windows(1).single()
        feed.heard(live)
        assertEquals(held.takeLast(BargeInGate.PRE_ROLL_WINDOWS) + live, speechToText.sent)
    }

    @Test
    fun speechToTextStepsAreTimedFromTheEndOfTheTurn() = runTest {
        val marks = RecordedMarks()
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val feed = SpeechToTextFeed(FakeSpeechToText(TestClock(testScheduler.timeSource)), timer)
        timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        assertEquals("Any codes on my car?", feed.finalText(overOtto = false) { true })
        assertEquals(listOf(TurnMark.SpeechToTextTail(SpeechToTextStep.Final(20), 200.milliseconds)), marks.all<TurnMark.SpeechToTextTail>())
    }

    @Test
    fun aMicCutForgetsTheHeldAudioSoItNeverJoinsTheNextTurn() = runTest {
        feed.userFinished()
        windows(40).forEach { feed.heard(it) }
        feed.micCut()
        feed.userStarted(TurnDetector.MAX_PRE_ROLL_WINDOWS)
        val live = AudioWindow(shortArrayOf(-1), TimeSource.Monotonic.markNow())
        feed.heard(live)
        assertEquals(listOf(live), speechToText.sent)
    }
}
