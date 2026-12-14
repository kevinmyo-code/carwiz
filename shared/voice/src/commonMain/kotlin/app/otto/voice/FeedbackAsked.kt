package app.otto.voice

data class FeedbackAsked(val type: FeedbackType, val summary: String) {
    fun feedback(userSaid: String, turnMarks: List<List<String>>): Feedback = when (type) {
        FeedbackType.Suggestion -> Feedback.Suggestion(summary, userSaid)
        FeedbackType.Problem -> Feedback.Problem(summary, userSaid, turnMarks)
    }

    companion object {
        const val SUMMARY_CHARS = 1_000
        private const val TYPE = "type"
        private const val SUMMARY = "summary"

        val parameters = listOf(
            ToolParameter(
                TYPE,
                ParameterType.OneOf(FeedbackType.entries.map { it.wire }),
                "suggestion for an idea or a wish, problem for something in the app that went wrong.",
            ),
            ToolParameter(
                SUMMARY,
                ParameterType.Text,
                "What the user wants the team to know, in one plain line that reads well after \"Got it:\", such as " +
                    "\"the app should show fuel economy\" or \"the app keeps disconnecting from the adapter\".",
            ),
        )

        fun of(arguments: Map<String, String>): FeedbackAsked? {
            val type = FeedbackType.entries.firstOrNull { it.wire == arguments[TYPE]?.trim() } ?: return null
            val summary = arguments[SUMMARY]?.trim()?.trimEnd('.', '!', '?', ' ')?.takeIf { it.isNotEmpty() } ?: return null
            return FeedbackAsked(type, summary.take(SUMMARY_CHARS))
        }
    }
}
