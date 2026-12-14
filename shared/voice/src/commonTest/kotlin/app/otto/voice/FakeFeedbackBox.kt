package app.otto.voice

import kotlinx.coroutines.delay

class FakeFeedbackBox(private val answer: suspend () -> FeedbackSent = { FeedbackSent.Sent }, private val takesMs: Long = 200) : FeedbackBox {
    val sent = mutableListOf<Feedback>()

    override suspend fun send(feedback: Feedback): FeedbackSent {
        sent += feedback
        delay(takesMs)
        return answer()
    }
}

val unusedFeedbackBox = FeedbackBox { error("this test sends no feedback") }

val unusedFeedback: FeedbackTool get() = FeedbackTool(unusedFeedbackBox, RecentTurnMarks()) {}
