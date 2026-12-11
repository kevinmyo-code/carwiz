package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class TurnTimerTest {
    private val clock = TestTimeSource()
    private val recorded = RecordedMarks()
    private val timer = TurnTimer(clock, recorded)

    @Test
    fun pickupIsTimedFromTheCallStart() {
        timer.callStarted()
        clock += 40.milliseconds
        timer.pickupHanded()
        assertEquals(listOf<TurnMark>(TurnMark.Pickup(40.milliseconds)), recorded.marks)
    }

    @Test
    fun aPickupBeforeTheCallStartedFailsLoudly() {
        assertFailsWith<IllegalStateException> { timer.pickupHanded() }
    }

    @Test
    fun theFirstAnswerAudioIsTimedFromTheUsersLastWordOncePerTurn() {
        timer.turnEnded(TurnEndReason.Early, 320.milliseconds)
        clock += 900.milliseconds
        timer.answerAudioHanded()
        clock += 400.milliseconds
        timer.answerAudioHanded()
        assertEquals(
            listOf(TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds), TurnMark.FirstAudio(1_220.milliseconds)),
            recorded.marks,
        )
    }

    @Test
    fun modelAndToolTimesRunFromTheirOwnStart() {
        val sent = timer.stopwatch()
        clock += 350.milliseconds
        timer.firstToken(1, sent)
        val tool = timer.stopwatch()
        clock += 12.milliseconds
        timer.toolRan("read_codes", tool)
        assertEquals(
            listOf(TurnMark.ModelFirstToken(1, 350.milliseconds), TurnMark.ToolTime("read_codes", 12.milliseconds)),
            recorded.marks,
        )
    }

    @Test
    fun bargeInStopIsTimedFromTheBargeInToTheSpeakerStopping() {
        timer.bargeInHeard()
        clock += 15.milliseconds
        timer.speechStopped()
        timer.speechStopped()
        assertEquals(listOf<TurnMark>(TurnMark.BargeInStop(15.milliseconds)), recorded.marks)
    }

    @Test
    fun speechStoppedWithoutABargeInIsNoBargeInMark() {
        timer.speechStopped()
        assertTrue(recorded.marks.isEmpty())
    }
}
