package app.otto.voice

data class FeedbackAsked(val type: FeedbackType, val summary: String) {
    fun feedback(userWords: List<String>, turnMarks: List<List<String>>): Feedback = when (type) {
        FeedbackType.Suggestion -> Feedback.Suggestion(summary, userWords)
        FeedbackType.Problem -> Feedback.Problem(summary, userWords, turnMarks)
    }

    companion object {
        private const val TYPE = "type"
        private const val SUMMARY = "summary"

        val parameters = listOf(
            ToolParameter(
                TYPE,
                ParameterType.OneOf(FeedbackType.entries.map { it.wire }),
                "suggestion for an idea or a wish, problem for something in the app that went wrong.",
            ),
            ToolParameter(SUMMARY, ParameterType.Text, "The one-line summary you read back and the user said yes to."),
        )

        fun of(arguments: Map<String, String>): FeedbackAsked? {
            val type = FeedbackType.entries.firstOrNull { it.wire == arguments[TYPE]?.trim() } ?: return null
            val summary = arguments[SUMMARY]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return FeedbackAsked(type, summary)
        }
    }
}
