package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class TurnTimerTest {
    private val clock = TestTimeSource()
    private val recorded = RecordedMarks()
    private val timer = TurnTimer(clock, recorded)

    @Test
    fun pickupIsTimedFromTheCallStartAndTheGreetingIsHeardOnceTheAudioAheadOfItHasPlayed() {
        timer.callStarted()
        clock += 40.milliseconds
        timer.pickupHanded(heardIn = 760.milliseconds)
        assertEquals(listOf(TurnMark.Pickup(40.milliseconds), TurnMark.GreetingHeard(800.milliseconds)), recorded.marks)
    }

    @Test
    fun aPickupBeforeTheCallStartedFailsLoudly() {
        assertFailsWith<IllegalStateException> { timer.pickupHanded(heardIn = 0.milliseconds) }
    }

    @Test
    fun theFirstAnswerTextIsTimedFromTheUsersLastWordOncePerTurn() {
        timer.turnEnded(TurnEndReason.Finished, 352.milliseconds)
        clock += 600.milliseconds
        timer.answerTextHanded()
        clock += 50.milliseconds
        timer.answerTextHanded()
        assertEquals(
            listOf(TurnMark.EndOfTurn(TurnEndReason.Finished, 352.milliseconds), TurnMark.TtsFirstText(952.milliseconds)),
            recorded.marks,
        )
    }

    @Test
    fun aTypedTurnMarksNoFirstAnswerText() {
        timer.turnEnded(TurnEndReason.Finished, 352.milliseconds)
        timer.typedTurnStarted()
        timer.answerTextHanded()
        assertTrue(recorded.marks.none { it is TurnMark.TtsFirstText })
    }

    @Test
    fun theFirstAnswerAudioIsTimedFromTheUsersLastWordOncePerTurn() {
        timer.turnEnded(TurnEndReason.Early, 320.milliseconds)
        clock += 900.milliseconds
        timer.answerAudioHanded(behindSound = 250.milliseconds)
        clock += 400.milliseconds
        timer.answerAudioHanded(behindSound = Duration.ZERO)
        assertEquals(
            listOf(TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds), TurnMark.FirstAudio(1_220.milliseconds, behindSound = 250.milliseconds)),
            recorded.marks,
        )
    }

    @Test
    fun anEndThatThePhoneNoticedLateIsStillTimedFromTheUsersLastWord() {
        timer.turnEnded(TurnEndReason.Early, afterLastWord = 640.milliseconds, silenceHeard = 352.milliseconds)
        clock += 200.milliseconds
        timer.answerAudioHanded(behindSound = Duration.ZERO)
        assertEquals(
            listOf(TurnMark.EndOfTurn(TurnEndReason.Early, afterLastWord = 640.milliseconds, silenceHeard = 352.milliseconds), TurnMark.FirstAudio(840.milliseconds, behindSound = Duration.ZERO)),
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
    fun theFirstModelRequestAfterATurnEndsIsTimedFromTheEndOfTurn() {
        timer.turnEnded(TurnEndReason.Early, 320.milliseconds)
        clock += 450.milliseconds
        timer.modelRequested()
        clock += 900.milliseconds
        timer.modelRequested()
        assertEquals(
            listOf(TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds), TurnMark.ModelRequest(450.milliseconds)),
            recorded.marks,
        )
    }

    @Test
    fun aTypedTurnIsNotTimedFromASpokenTurnThatNeverReachedTheModel() {
        timer.turnEnded(TurnEndReason.Early, 320.milliseconds)
        clock += 8_000.milliseconds
        timer.typedTurnStarted()
        timer.modelRequested()
        timer.answerAudioHanded(Duration.ZERO)
        assertEquals(listOf(TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds), TurnMark.TypedTurn), recorded.marks)
    }

    @Test
    fun aModelRequestWithNoTurnEndIsNotTimed() {
        timer.modelRequested()
        assertTrue(recorded.marks.isEmpty())
    }

    @Test
    fun speechToTextStepsAreTimedFromTheEndOfTheirOwnTurn() {
        timer.turnEnded(TurnEndReason.Early, 320.milliseconds)
        val steps = timer.speechToTextSteps()
        clock += 30.milliseconds
        steps(SpeechToTextStep.EndSent)
        clock += 400.milliseconds
        timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        clock += 20.milliseconds
        steps(SpeechToTextStep.Final(21))
        assertEquals(
            listOf(
                TurnMark.SpeechToTextTail(SpeechToTextStep.EndSent, 30.milliseconds),
                TurnMark.SpeechToTextTail(SpeechToTextStep.Final(21), 450.milliseconds),
            ),
            recorded.all<TurnMark.SpeechToTextTail>(),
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
    fun aStopAfterABargeInIsOverIsNotTimedFromIt() {
        timer.bargeInHeard()
        timer.bargeInOver()
        clock += 4_000.milliseconds
        timer.speechStopped()
        assertEquals(emptyList(), recorded.marks)
    }

    @Test
    fun onceANodWentByNothingLaterIsTimedAsItsAnswer() {
        timer.turnEnded(TurnEndReason.Finished, 352.milliseconds)
        timer.nodWentBy()
        timer.modelRequested()
        timer.answerTextHanded()
        timer.answerAudioHanded(behindSound = Duration.ZERO)
        assertEquals(listOf(TurnMark.EndOfTurn(TurnEndReason.Finished, 352.milliseconds), TurnMark.TurnLetGo(WhyLetGo.OnlyANod)), recorded.marks)
    }

    @Test
    fun theAnswerToANodThatWaitedIsTimedFromTheEndOfOttosSentence() {
        timer.turnEnded(TurnEndReason.Finished, 352.milliseconds)
        val known = timer.stopwatch()
        clock += 1_500.milliseconds
        timer.nodWaited(known)
        clock += 700.milliseconds
        timer.answerAudioHanded(behindSound = Duration.ZERO)
        assertEquals(listOf(TurnMark.NodWaited(1_500.milliseconds), TurnMark.FirstAudio(700.milliseconds, Duration.ZERO)), recorded.marks.drop(1))
    }

    @Test
    fun speechStoppedWithoutABargeInIsNoBargeInMark() {
        timer.speechStopped()
        assertTrue(recorded.marks.isEmpty())
    }
}
