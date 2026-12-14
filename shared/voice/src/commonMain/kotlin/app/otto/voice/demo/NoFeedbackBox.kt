package app.otto.voice.demo

import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent

object NoFeedbackBox : FeedbackBox {
    override suspend fun send(feedback: Feedback): FeedbackSent = FeedbackSent.Failed("no_backend")
}
