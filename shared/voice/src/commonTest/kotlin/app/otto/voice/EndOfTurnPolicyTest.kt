package app.otto.voice

import app.otto.voice.EndOfTurnPolicy.Action
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EndOfTurnPolicyTest {
    private val speech = 0.9f
    private val quiet = 0.05f

    private fun said(
        windows: Int = 20,
        smart: Boolean = true,
        answerDue: Boolean = false,
        wordsFinished: () -> Boolean = { false },
    ): EndOfTurnPolicy {
        val policy = EndOfTurnPolicy(smart, answerExpected = { answerDue }, wordsFinished = wordsFinished)
        repeat(windows) { policy.onWindow(speech) }
        assertTrue(policy.inActivity)
        return policy
    }

    private fun silence(policy: EndOfTurnPolicy, ms: Int): List<Action> =
        (0 until ms step EndOfTurnPolicy.WINDOW_MS).flatMap { policy.onWindow(quiet) }

    private fun ended(policy: EndOfTurnPolicy, ms: Int): Action.EndActivity =
        silence(policy, ms).filterIsInstance<Action.EndActivity>().single()

    private fun firstVerdict(policy: EndOfTurnPolicy, arriveMs: Int, score: Float): List<Action> {
        val check = silence(policy, arriveMs).filterIsInstance<Action.RequestCheck>().single()
        assertEquals(EndOfTurnPolicy.GATE_MS, check.silenceMs)
        return policy.onCheckResult(check.checkId, score)
    }

    @Test
    fun speechStartsAfterThe200MsConfirmNotBefore() {
        val policy = EndOfTurnPolicy(true)
        val got = (1..7).map { policy.onWindow(speech) }
        assertTrue(got.take(6).all { it.isEmpty() })
        assertEquals(Action.StartActivity(7), got[6].single())
    }

    @Test
    fun aBlipShorterThanTheConfirmNeverStartsATurn() {
        val policy = EndOfTurnPolicy(true)
        repeat(4) { assertTrue(policy.onWindow(speech).isEmpty()) }
        assertTrue(policy.onWindow(quiet).isEmpty())
        assertFalse(policy.inActivity)
    }

    @Test
    fun oneCheckStartsAtThe192MsGate() {
        val checks = silence(said(), 300).filterIsInstance<Action.RequestCheck>()
        assertEquals(listOf(EndOfTurnPolicy.GATE_MS), checks.map { it.silenceMs })
    }

    @Test
    fun noVerdictEndsTheTurnAtTheBase() {
        val end = ended(said(), 800)
        assertEquals(TurnEndReason.Base, end.reason)
        assertEquals(704, end.silenceMs)
    }

    @Test
    fun aClearDoneLandingBeforeTheEarlyMarkEndsAtTheFirstWindowPastIt() {
        val policy = said()
        assertTrue(firstVerdict(policy, 288, 0.97f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Early, end.reason)
        assertEquals(320, end.silenceMs)
        assertEquals(EndOfTurnPolicy.EARLY_THRESHOLD, end.earlyBar)
    }

    @Test
    fun aClearDoneLandingAfterTheEarlyMarkEndsOnArrival() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(), 352, 0.97f).single())
        assertEquals(TurnEndReason.Early, end.reason)
        assertEquals(352, end.silenceMs)
    }

    @Test
    fun theEarlyBarIsInclusiveAt095And094KeepsThe500MsRule() {
        assertEquals(TurnEndReason.Early, assertIs<Action.EndActivity>(firstVerdict(said(), 352, 0.95f).single()).reason)
        val under = said()
        assertTrue(firstVerdict(under, 352, 0.94f).isEmpty())
        val end = ended(under, 400)
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(512, end.silenceMs)
    }

    @Test
    fun aDoneLandingBetween500MsAndTheBaseEndsOnTheVerdict() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(), 544, 0.9f).single())
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(544, end.silenceMs)
    }

    @Test
    fun aHighScoreAfterANotDoneInTheSameSilenceNeverEndsEarly() {
        val policy = said()
        val again = assertIs<Action.RequestCheck>(firstVerdict(policy, 224, 0.2f).single())
        silence(policy, 64)
        assertTrue(policy.onCheckResult(again.checkId, 0.99f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(512, end.silenceMs)
    }

    @Test
    fun notDoneBeforeTheBaseHoldsAndRechecksOneAtATime() {
        val policy = said()
        val second = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.2f).single())
        assertTrue(silence(policy, 600).none { it is Action.EndActivity || it is Action.RequestCheck })
        val third = assertIs<Action.RequestCheck>(policy.onCheckResult(second.checkId, 0.3f).single())
        silence(policy, 200)
        val end = assertIs<Action.EndActivity>(policy.onCheckResult(third.checkId, 0.8f).single())
        assertEquals(TurnEndReason.Extended, end.reason)
        assertEquals(listOf(0.2f, 0.3f, 0.8f), end.scores.map { it.score })
        assertTrue(end.silenceMs > EndOfTurnPolicy.BASE_MS)
    }

    @Test
    fun aHeldTurnEndsAtTheCap() {
        val policy = said()
        var id = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.1f).single()).checkId
        var end: Action.EndActivity? = null
        var windows = 0
        while (end == null && windows < 200) {
            windows++
            end = policy.onWindow(quiet).filterIsInstance<Action.EndActivity>().firstOrNull()
            if (end == null && windows % 10 == 0) {
                id = assertIs<Action.RequestCheck>(policy.onCheckResult(id, 0.1f).single()).checkId
            }
        }
        assertEquals(TurnEndReason.Cap, end?.reason)
    }

    @Test
    fun speechResumingCancelsAPendingCheckAndAHold() {
        val policy = said()
        val next = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.1f).single())
        assertIs<Action.SpeechResumed>(policy.onWindow(speech).single())
        assertTrue(policy.onCheckResult(next.checkId, 0.99f).isEmpty())
        val got = silence(policy, 800)
        assertEquals(1, got.filterIsInstance<Action.RequestCheck>().size)
        assertEquals(TurnEndReason.Base, got.filterIsInstance<Action.EndActivity>().single().reason)
    }

    @Test
    fun speechResumingBetweenAClearDoneAndTheEarlyMarkCancelsTheEarlyEnd() {
        val policy = said()
        assertTrue(firstVerdict(policy, 288, 0.95f).isEmpty())
        assertIs<Action.SpeechResumed>(policy.onWindow(speech).single())
        val end = ended(policy, 800)
        assertEquals(TurnEndReason.Base, end.reason)
        assertNull(end.earlyBar)
    }

    @Test
    fun quietButNotSilentWindowsDoNotResumeSpeech() {
        val policy = said()
        silence(policy, 300)
        assertTrue(policy.onWindow(0.4f).none { it is Action.SpeechResumed })
    }

    @Test
    fun withoutSmartTurnItIsSilenceOnly() {
        val got = silence(said(smart = false), 800)
        assertTrue(got.none { it is Action.RequestCheck })
        assertEquals(TurnEndReason.Fallback, got.filterIsInstance<Action.EndActivity>().single().reason)
    }

    @Test
    fun smartTurnFailingLeavesSilenceOnlyNeverAnEarlyEnd() {
        val policy = said()
        val check = silence(policy, 288).filterIsInstance<Action.RequestCheck>().single()
        assertTrue(policy.onCheckFailed(check.checkId).isEmpty())
        val end = ended(policy, 500)
        assertEquals(TurnEndReason.Fallback, end.reason)
        assertEquals(704, end.silenceMs)
    }

    @Test
    fun aCheckThatFailsWhileHeldPastTheBaseEndsTheTurnAtOnce() {
        val policy = said()
        val next = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.1f).single())
        silence(policy, 500)
        assertEquals(TurnEndReason.Fallback, assertIs<Action.EndActivity>(policy.onCheckFailed(next.checkId).single()).reason)
    }

    @Test
    fun bargeInStartsTheActivityAtOnce() {
        val policy = EndOfTurnPolicy(true)
        assertEquals(Action.StartActivity(0), policy.forceStart())
        assertTrue(policy.inActivity)
    }

    @Test
    fun anUnclearDoneOnAShortStartWaits() {
        for (windows in listOf(7, 12)) {
            val policy = said(windows)
            assertTrue(firstVerdict(policy, 288, 0.94f).isEmpty())
            assertTrue(silence(policy, 1_400).none { it is Action.EndActivity })
            val end = ended(policy, 600)
            assertEquals(TurnEndReason.Short, end.reason)
            assertEquals(1_824, end.silenceMs)
        }
    }

    @Test
    fun aShortAnswerWhileOttoWaitsForOneEndsAsFastAsBefore() {
        val policy = said(7, answerDue = true)
        assertTrue(firstVerdict(policy, 288, 0.94f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(512, end.silenceMs)
    }

    @Test
    fun aBargeInStopWithAnUnclearDoneEndsAsFastAsBefore() {
        val policy = EndOfTurnPolicy(true)
        policy.forceStart()
        repeat(12) { policy.onWindow(speech) }
        assertTrue(firstVerdict(policy, 288, 0.94f).isEmpty())
        assertEquals(TurnEndReason.Finished, ended(policy, 400).reason)
    }

    @Test
    fun aShortReplyScoredClearStillEndsEarly() {
        assertEquals(TurnEndReason.Early, assertIs<Action.EndActivity>(firstVerdict(said(7), 352, 0.98f).single()).reason)
    }

    @Test
    fun aDoneWithFinishedWordsPastTheShortStartEndsEarlyOnTheLowerBar() {
        var asked = 0
        val policy = said(wordsFinished = { asked++; true })
        assertTrue(firstVerdict(policy, 288, 0.85f).isEmpty())
        val end = ended(policy, 100)
        assertEquals(TurnEndReason.Early, end.reason)
        assertEquals(EndOfTurnPolicy.EARLY_THRESHOLD_WORDS, end.earlyBar)
        assertEquals(1, asked)
    }

    @Test
    fun theSameDoneWithUnfinishedWordsKeepsThe500MsRule() {
        val policy = said(wordsFinished = { false })
        assertTrue(firstVerdict(policy, 288, 0.85f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Finished, end.reason)
        assertNull(end.earlyBar)
    }

    @Test
    fun finishedWordsNeverLowerTheBarOnAShortStart() {
        var asked = 0
        val policy = said(7, wordsFinished = { asked++; true })
        assertTrue(firstVerdict(policy, 288, 0.94f).isEmpty())
        silence(policy, 1_400)
        assertEquals(TurnEndReason.Short, ended(policy, 600).reason)
        assertEquals(0, asked)
    }
}
