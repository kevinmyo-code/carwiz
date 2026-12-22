package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CallRatingTest {
    private val file = FakePastCallsFile()
    private var now = today
    private val call = aCallWorthRating(today - 1.hours)

    private fun history() = CallHistory(file, FakeUnreadableCopy(), { now }, VoiceLog {})

    private suspend fun reloaded() = history().run {
        load()
        (calls.value as PastCalls.Kept).calls
    }

    private fun savedCall(rating: String) = """{"calls":[{"startedMs":${call.started.toEpochMilliseconds()},"lengthMs":84000,"lines":[]$rating}]}"""

    @Test
    fun everyRatingIsStillThereAfterTheAppStartsAgain() = runTest {
        val ratings = listOf(CallRating.Good, CallRating.Skipped) + BadCallWhy.entries.map { CallRating.Bad(it) }
        val history = history()
        history.keep(call)
        val reread = ratings.map { rating ->
            assertTrue(history.rate(call.started, rating))
            reloaded().single().rating
        }
        assertEquals(ratings, reread)
    }

    @Test
    fun ratingOneCallLeavesTheOthersAlone() = runTest {
        val older = aCallWorthRating(today - 3.hours)
        val history = history()
        history.keep(older)
        history.keep(call)
        history.rate(call.started, CallRating.Good)
        assertEquals(listOf(call.copy(rating = CallRating.Good), older), reloaded())
    }

    @Test
    fun aCallSavedBeforeRatingsExistedHasNoRating() = runTest {
        file.text = savedCall(rating = "")
        assertNull(reloaded().single().rating)
    }

    @Test
    fun aRatingThisVersionDoesNotKnowReadsAsNoRatingAndKeepsTheCall() = runTest {
        val unknown = listOf("Brilliant", "Bad.Rude", "").map { saved ->
            file.text = savedCall(rating = ""","rating":"$saved"""")
            reloaded().single().rating
        }
        assertEquals(listOf(null, null, null), unknown)
    }

    @Test
    fun ratingACallThatIsGoneBringsNothingBack() = runTest {
        val history = history()
        history.keep(call)
        history.delete(call.started)
        history.rate(call.started, CallRating.Good)
        assertEquals(emptyList(), reloaded())
    }

    @Test
    fun aRatedCallKeepsItsRatingWhenItsTranscriptIsSent() = runTest {
        val history = history()
        history.keep(call.copy(training = TrainingCopy.Due))
        history.rate(call.started, CallRating.Good)
        history.mark(call.started, TrainingCopy.Sent)
        assertEquals(listOf(call.copy(training = TrainingCopy.Sent, rating = CallRating.Good)), reloaded())
    }

    @Test
    fun theAskGoesAwayOnItsOwnWhenTheCallIsTooOld() = runTest {
        val history = history()
        history.keep(call)
        val asks = mutableListOf<RateAsk?>()
        backgroundScope.launch { history.rateAsk.collect { asks += it } }
        runCurrent()
        now += 12.hours
        advanceTimeBy(1.minutes)
        runCurrent()
        assertEquals(listOf(RateAsk(call.started, RateQuestion.HowItWent), null), asks)
    }
}
