package app.otto.voice

enum class FeedbackType(val wire: String, val noun: String) {
    Suggestion("suggestion", "idea"),
    Problem("problem", "issue"),
}

sealed interface Feedback {
    val type: FeedbackType
    val summary: String
    val userSaid: String
    val readBack: String get() = "Got it: $summary. Is that the ${type.noun}? Say yes and I'll send it to the team."

    data class Suggestion(override val summary: String, override val userSaid: String) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Suggestion
    }

    data class Problem(override val summary: String, override val userSaid: String, val turnMarks: List<List<String>>) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Problem
    }
}
