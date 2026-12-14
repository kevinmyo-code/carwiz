package app.otto.voice

enum class FeedbackType(val wire: String) {
    Suggestion("suggestion"),
    Problem("problem"),
}

sealed interface Feedback {
    val type: FeedbackType
    val summary: String
    val userWords: List<String>

    data class Suggestion(override val summary: String, override val userWords: List<String>) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Suggestion
    }

    data class Problem(override val summary: String, override val userWords: List<String>, val turnMarks: List<List<String>>) : Feedback {
        override val type: FeedbackType get() = FeedbackType.Problem
    }
}
