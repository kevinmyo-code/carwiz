package app.otto.voice

enum class FeedbackType(val wire: String) {
    Suggestion("suggestion"),
    Problem("problem"),
}

sealed interface Feedback {
    val type: FeedbackType
    val summary: String
    val userSaid: String
    val readBack: String get() = "Got it: $summary. Want me to send that to the team?"

    data class Suggestion(override val summary: String, override val userSaid: String) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Suggestion
    }

    data class Problem(override val summary: String, override val userSaid: String, val turnMarks: List<List<String>>) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Problem
    }
}
