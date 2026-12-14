package app.otto.voice

enum class FeedbackType(val wire: String, val readBack: (String) -> String) {
    Suggestion("suggestion", { summary -> "Got it: $summary. Want me to send that to the team?" }),
    Problem("problem", { problem -> "Got it: $problem. Want me to send that to the team?" }),
}

sealed interface Feedback {
    val type: FeedbackType
    val summary: String
    val userSaid: String

    data class Suggestion(override val summary: String, override val userSaid: String) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Suggestion
    }

    data class Problem(override val summary: String, override val userSaid: String, val turnMarks: List<List<String>>) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Problem
    }
}
