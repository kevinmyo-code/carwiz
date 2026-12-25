package app.otto.graph

import app.otto.voice.Feedback
import app.otto.voice.FeedbackType
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class UnsentReport(val id: String, val at: String, val type: FeedbackType, val summary: String, val userSaid: String, val turnMarks: List<List<String>>) {
    fun feedback(): Feedback = when (type) {
        FeedbackType.Suggestion -> Feedback.Suggestion(summary, userSaid)
        FeedbackType.Problem -> Feedback.Problem(summary, userSaid, turnMarks)
    }

    fun age(now: Instant): Duration = now - Instant.parse(at)

    fun isSame(other: UnsentReport): Boolean = other.id == id

    companion object {
        fun of(id: String, at: Instant, feedback: Feedback) =
            UnsentReport(id, at.toString(), feedback.type, feedback.summary, feedback.userSaid, (feedback as? Feedback.Problem)?.turnMarks.orEmpty())
    }
}
