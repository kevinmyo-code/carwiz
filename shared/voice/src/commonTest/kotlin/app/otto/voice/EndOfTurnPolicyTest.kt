package app.otto.voice

import app.otto.voice.EndOfTurnPolicy.Action
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EndOfTurnPolicyTest {
    private val speech = 0.9f
    private val quiet = 0.05f

    private fun said(windows: Int = 20, wordsFinished: Boolean = false): EndOfTurnPolicy =
        said(windows) { if (wordsFinished) WordsRead.Finished else WordsRead.Unknown }

    private fun said(windows: Int = 20, words: () -> WordsRead): EndOfTurnPolicy {
        val policy = EndOfTurnPolicy(words)
        repeat(windows) { policy.onWindow(speech) }
        assertTrue(policy.inActivity)
        return policy
    }

    private fun silence(policy: EndOfTurnPolicy, ms: Int, over: Float? = null): List<Action> =
        (0 until ms step AudioWindow.MS).flatMap { policy.onWindow(quiet, over.takeIf { policy.asksTheListenerAtThePause(quiet) }) }

    private fun verdict(policy: EndOfTurnPolicy, checkId: Int, score: Float, over: Float?): List<Action> =
        policy.onCheckResult(checkId, score, over.takeIf { policy.asksTheListenerAboutTheCheck(checkId, score) })

    private fun ended(policy: EndOfTurnPolicy, ms: Int): Action.EndActivity =
        silence(policy, ms).filterIsInstance<Action.EndActivity>().single()

    private fun firstVerdict(policy: EndOfTurnPolicy, arriveMs: Int, score: Float, over: Float? = null): List<Action> {
        val check = silence(policy, arriveMs, over).filterIsInstance<Action.RequestCheck>().single()
        return verdict(policy, check.checkId, score, over)
    }

    @Test
    fun speechStartsAfterThe200MsConfirmNotBefore() {
        val policy = EndOfTurnPolicy()
        val got = (1..7).map { policy.onWindow(speech) }
        assertTrue(got.take(6).all { it.isEmpty() })
        assertEquals(Action.StartActivity(7), got[6].single())
    }

    @Test
    fun aBlipShorterThanTheConfirmNeverStartsATurn() {
        val policy = EndOfTurnPolicy()
        repeat(4) { assertTrue(policy.onWindow(speech).isEmpty()) }
        assertTrue(policy.onWindow(quiet).isEmpty())
        assertFalse(policy.inActivity)
    }

    @Test
    fun oneCheckStartsAtThe192MsGate() {
        val policy = said()
        assertTrue(silence(policy, EndOfTurnPolicy.GATE_MS - AudioWindow.MS).isEmpty())
        assertIs<Action.RequestCheck>(policy.onWindow(quiet).first())
        assertTrue(silence(policy, 300).none { it is Action.RequestCheck })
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
        assertTrue(firstVerdict(policy, 192, 0.97f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Early, end.reason)
        assertEquals(224, end.silenceMs)
    }

    @Test
    fun aClearDoneLandingAfterTheEarlyMarkEndsOnArrival() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(), 256, 0.97f).single())
        assertEquals(TurnEndReason.Early, end.reason)
        assertEquals(256, end.silenceMs)
    }

    @Test
    fun theEarlyBarIsInclusiveAt095And094KeepsTheFinishedRule() {
        assertEquals(TurnEndReason.Early, assertIs<Action.EndActivity>(firstVerdict(said(), 256, 0.95f).single()).reason)
        val under = said()
        assertTrue(firstVerdict(under, 256, 0.94f).isEmpty())
        val end = ended(under, 400)
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(352, end.silenceMs)
    }

    @Test
    fun anUnclearDoneEndsAt352Ms() {
        val policy = said()
        assertTrue(firstVerdict(policy, 224, 0.6f).isEmpty())
        val got = silence(policy, 400)
        assertEquals(listOf(Action.EndActivity(TurnEndReason.Finished, 352)), got)
    }

    @Test
    fun aDoneLandingBetweenTheFinishedMarkAndTheBaseEndsOnTheVerdict() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(), 384, 0.9f).single())
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(384, end.silenceMs)
    }

    @Test
    fun aHighScoreAfterANotDoneInTheSameSilenceNeverEndsEarly() {
        val policy = said()
        val again = assertIs<Action.RequestCheck>(firstVerdict(policy, 224, 0.2f).single())
        silence(policy, 64)
        assertTrue(policy.onCheckResult(again.checkId, 0.99f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Finished, end.reason)
        assertEquals(352, end.silenceMs)
    }

    @Test
    fun notDoneBeforeTheBaseHoldsAndRechecksOneAtATime() {
        val policy = said()
        val second = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.2f).single())
        assertTrue(silence(policy, 600).none { it is Action.EndActivity || it is Action.RequestCheck })
        val third = assertIs<Action.RequestCheck>(policy.onCheckResult(second.checkId, 0.3f).single())
        silence(policy, 96)
        val end = assertIs<Action.EndActivity>(policy.onCheckResult(third.checkId, 0.8f).single())
        assertEquals(TurnEndReason.Extended, end.reason)
        assertTrue(end.silenceMs > EndOfTurnPolicy.BASE_MS)
    }

    @Test
    fun aHeldTurnEndsAtTheHoldCapOf1200Ms() {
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
        assertEquals(Action.EndActivity(TurnEndReason.Cap, 1_216), end)
    }

    @Test
    fun aDoneRecheckBeforeTheHoldCapStillEndsTheTurnOnTheVerdict() {
        val policy = said()
        val next = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.1f).single())
        assertTrue(silence(policy, 704).none { it is Action.EndActivity })
        assertEquals(listOf(Action.EndActivity(TurnEndReason.Extended, 1_120)), policy.onCheckResult(next.checkId, 0.6f))
    }

    @Test
    fun speechResumingCancelsAPendingCheckAndAHold() {
        val policy = said()
        val next = assertIs<Action.RequestCheck>(firstVerdict(policy, 400, 0.1f).single())
        policy.onWindow(speech)
        assertTrue(policy.onCheckResult(next.checkId, 0.99f).isEmpty())
        val got = silence(policy, 800)
        assertEquals(1, got.filterIsInstance<Action.RequestCheck>().size)
        assertEquals(TurnEndReason.Base, got.filterIsInstance<Action.EndActivity>().single().reason)
    }

    @Test
    fun speechResumingBetweenAClearDoneAndTheEarlyMarkCancelsTheEarlyEnd() {
        val policy = said()
        assertTrue(firstVerdict(policy, 192, 0.95f).isEmpty())
        policy.onWindow(speech)
        assertEquals(TurnEndReason.Base, ended(policy, 800).reason)
    }

    @Test
    fun quietButNotSilentWindowsDoNotResumeSpeech() {
        val policy = said()
        silence(policy, 320)
        assertTrue(policy.onWindow(0.4f).isEmpty())
        val end = ended(policy, 400)
        assertEquals(TurnEndReason.Base, end.reason)
        assertEquals(704, end.silenceMs)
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
        val policy = EndOfTurnPolicy()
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
    fun aBargeInStopWithAnUnclearDoneEndsAsFastAsBefore() {
        val policy = EndOfTurnPolicy()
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
    fun aPauseIsMarkedOnceAtTheGate() {
        val actions = silence(said(), 600)
        val paused = actions.filterIsInstance<Action.Paused>().single()
        assertEquals(EndOfTurnPolicy.GATE_MS, paused.silenceMs)
    }

    @Test
    fun speechAfterThePauseMarkIsMarkedAsKeptTalking() {
        val policy = said()
        silence(policy, 320)
        assertEquals(listOf(Action.KeptTalking), policy.onWindow(speech))
    }

    @Test
    fun speechAfterAGapShorterThanThePauseMarkIsNotMarked() {
        val policy = said()
        silence(policy, 160)
        assertEquals(emptyList(), policy.onWindow(speech))
    }

    @Test
    fun speechResumingAfterAPauseLetsTheNextSilenceMarkAnother() {
        val policy = said()
        silence(policy, 400)
        policy.onWindow(speech)
        assertEquals(1, silence(policy, 400).filterIsInstance<Action.Paused>().size)
    }

    @Test
    fun aClearDoneEndsTheTurnBeforeThePauseMark() {
        val policy = said()
        assertTrue(firstVerdict(policy, 192, 0.97f).isEmpty())
        assertEquals(listOf(Action.EndActivity(TurnEndReason.Early, 224)), silence(policy, 400))
    }

    @Test
    fun aScoreOf080EndsEarlyWhenTheWordsReadFinished() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(wordsFinished = true), 352, 0.80f).single())
        assertEquals(TurnEndReason.Early, end.reason)
    }

    @Test
    fun aScoreOf080WaitsForTheFinishedRuleWhenTheWordsReadUnfinished() {
        val policy = said(wordsFinished = false)
        assertTrue(firstVerdict(policy, 288, 0.85f).isEmpty())
        assertEquals(TurnEndReason.Finished, ended(policy, 400).reason)
    }

    @Test
    fun aScoreOf080NeverEndsAShortStartEarly() {
        val policy = said(windows = 10, wordsFinished = true)
        assertTrue(firstVerdict(policy, 352, 0.85f).isEmpty())
        assertEquals(TurnEndReason.Short, ended(policy, 2_000).reason)
    }

    @Test
    fun aScoreUnder080NeverEndsEarlyWhateverTheWords() {
        val policy = said(wordsFinished = true)
        assertTrue(firstVerdict(policy, 288, 0.79f).isEmpty())
        assertEquals(TurnEndReason.Finished, ended(policy, 400).reason)
    }

    @Test
    fun aFinishedVerdictOnWordsEndingOpenWaitsForTheBase() {
        val policy = said { WordsRead.Open }
        assertTrue(firstVerdict(policy, 288, 0.7f).isEmpty())
        val end = ended(policy, 800)
        assertEquals(TurnEndReason.OpenWords, end.reason)
        assertEquals(704, end.silenceMs)
    }

    @Test
    fun aClearVerdictOnWordsEndingOpenAlsoWaitsForTheBase() {
        val policy = said { WordsRead.Open }
        assertTrue(firstVerdict(policy, 192, 0.97f).isEmpty())
        assertEquals(TurnEndReason.OpenWords, ended(policy, 800).reason)
    }

    @Test
    fun wordsThatCatchUpClosedEndAnOpenWaitAtOnce() {
        var read = WordsRead.Open
        val policy = said { read }
        assertTrue(firstVerdict(policy, 288, 0.7f).isEmpty())
        assertTrue(silence(policy, 160).none { it is Action.EndActivity })
        read = WordsRead.Finished
        assertEquals(Action.EndActivity(TurnEndReason.Finished, 480), policy.onWindow(quiet).single())
    }

    @Test
    fun speechResumingDuringAnOpenWaitKeepsTheTurn() {
        val policy = said { WordsRead.Open }
        assertTrue(firstVerdict(policy, 288, 0.7f).isEmpty())
        assertTrue(silence(policy, 192).none { it is Action.EndActivity })
        assertEquals(listOf(Action.KeptTalking), policy.onWindow(speech))
        assertTrue(policy.speaking)
    }

    @Test
    fun aShortStartOnWordsEndingOpenKeepsItsLongerWait() {
        val policy = said(windows = 10) { WordsRead.Open }
        assertTrue(firstVerdict(policy, 288, 0.7f).isEmpty())
        assertEquals(TurnEndReason.Short, ended(policy, 2_000).reason)
    }

    @Test
    fun aListenerThatHearsTheEndMarksThePauseAt64MsNotBefore() {
        val policy = said()
        assertTrue(silence(policy, 32, over = 0.9f).isEmpty())
        assertEquals(listOf(Action.Paused(64)), silence(policy, 32, over = 0.1f))
    }

    @Test
    fun aListenerUnderTheFlushBarLeavesThePauseMarkAtTheGate() {
        val pauses = silence(said(), 600, over = 0.09f).filterIsInstance<Action.Paused>()
        assertEquals(listOf(Action.Paused(192)), pauses)
    }

    @Test
    fun theListenerIsAskedOnceInEachSilenceAt64Ms() {
        val policy = said()
        fun askedAt(silenceMs: Int) = (AudioWindow.MS..silenceMs step AudioWindow.MS).filter { policy.asksTheListenerAtThePause(quiet).also { policy.onWindow(quiet) } }
        assertEquals(listOf(64), askedAt(416))
        policy.onWindow(speech)
        assertEquals(listOf(64), askedAt(416))
        policy.onWindow(speech)
        policy.onWindow(quiet)
        assertFalse(policy.asksTheListenerAtThePause(speech))
    }

    @Test
    fun theListenerIsAskedAboutAVerdictOnlyWhenItCouldKeepALongTurnOpen() {
        val long = said(windows = 47)
        val check = silence(long, 256).filterIsInstance<Action.RequestCheck>().single().checkId
        assertTrue(long.asksTheListenerAboutTheCheck(check, 0.5f))
        assertFalse(long.asksTheListenerAboutTheCheck(check, 0.49f))
        assertFalse(long.asksTheListenerAboutTheCheck(check + 1, 0.99f))
        val short = said(windows = 46)
        val shortCheck = silence(short, 256).filterIsInstance<Action.RequestCheck>().single().checkId
        assertFalse(short.asksTheListenerAboutTheCheck(shortCheck, 0.99f))
    }

    @Test
    fun aVerdictThatComesAfterTheUserSpeaksAgainAsksTheListenerNothing() {
        val policy = said(windows = 47)
        val check = silence(policy, 256).filterIsInstance<Action.RequestCheck>().single().checkId
        policy.onWindow(speech)
        assertFalse(policy.asksTheListenerAboutTheCheck(check, 0.99f))
    }

    @Test
    fun anEarlyPauseIsMarkedOnceAndTheCheckStillStartsAtTheGate() {
        val policy = said()
        assertEquals(listOf(Action.Paused(64)), silence(policy, 160, over = 0.5f))
        assertIs<Action.RequestCheck>(policy.onWindow(quiet).single())
        assertTrue(silence(policy, 320, over = 0.5f).isEmpty())
    }

    @Test
    fun speechAfterAnEarlyPauseIsMarkedAsKeptTalkingAndTheNextSilenceMayPauseEarlyAgain() {
        val policy = said()
        silence(policy, 96, over = 0.5f)
        assertEquals(listOf(Action.KeptTalking), policy.onWindow(speech))
        assertEquals(listOf(Action.Paused(64)), silence(policy, 96, over = 0.5f))
    }

    @Test
    fun aFinishedVerdictThatTheListenerDisagreesWithHoldsAndRechecks() {
        val policy = said(windows = 47)
        val next = assertIs<Action.RequestCheck>(firstVerdict(policy, 256, 0.99f, over = 0.07f).single())
        assertTrue(silence(policy, 640, over = 0.07f).none { it is Action.EndActivity })
        assertIs<Action.RequestCheck>(verdict(policy, next.checkId, 0.99f, over = 0.07f).single())
        assertEquals(TurnEndReason.Cap, silence(policy, 600, over = 0.07f).filterIsInstance<Action.EndActivity>().single().reason)
    }

    @Test
    fun aShortAnswerEndsOnSmartTurnAloneWhateverTheListenerScores() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(windows = 46), 256, 0.99f, over = 0.01f).single())
        assertEquals(Action.EndActivity(TurnEndReason.Early, 256), end)
    }

    @Test
    fun aRecheckEndsTheTurnOnceTheListenerAgrees() {
        val policy = said(windows = 47)
        val next = assertIs<Action.RequestCheck>(firstVerdict(policy, 256, 0.99f, over = 0.01f).single())
        policy.onWindow(quiet)
        assertTrue(verdict(policy, next.checkId, 0.99f, over = 0.08f).isEmpty())
        val end = silence(policy, 96, over = 0.08f).filterIsInstance<Action.EndActivity>().single()
        assertEquals(Action.EndActivity(TurnEndReason.Finished, 352), end)
    }

    @Test
    fun aListenerThatAgreesLeavesAClearDoneEndingEarly() {
        val end = assertIs<Action.EndActivity>(firstVerdict(said(), 256, 0.97f, over = 0.08f).single())
        assertEquals(Action.EndActivity(TurnEndReason.Early, 256), end)
    }

    @Test
    fun aListenerThatHearsTheEndNeverEndsATurnThatSmartTurnCallsUnfinished() {
        val policy = said()
        assertIs<Action.RequestCheck>(firstVerdict(policy, 256, 0.4f, over = 0.99f).single())
        assertTrue(silence(policy, 640, over = 0.99f).none { it is Action.EndActivity })
    }

    @Test
    fun theFirstSilenceOfTheNextTurnForgetsTheListenersLastScore() {
        val policy = said(windows = 47)
        firstVerdict(policy, 256, 0.99f, over = 0.01f)
        policy.onWindow(speech)
        assertEquals(TurnEndReason.Early, assertIs<Action.EndActivity>(firstVerdict(policy, 256, 0.97f).single()).reason)
    }
}
