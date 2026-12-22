package app.otto.sims

import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent

class SimTeam : FeedbackBox {
    private val got = mutableListOf<Feedback>()

    val feedback: List<Feedback> get() = synchronized(got) { got.toList() }

    override suspend fun send(feedback: Feedback): FeedbackSent {
        synchronized(got) { got += feedback }
        return FeedbackSent.Sent
    }
}
