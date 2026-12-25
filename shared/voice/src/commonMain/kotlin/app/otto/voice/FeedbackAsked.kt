package app.otto.voice

data class FeedbackAsked(val type: FeedbackType, val summary: String) {
    fun feedback(userSaid: String, turnMarks: List<List<String>>): Feedback {
        val named = ReportVin.masked(summary)
        val said = ReportVin.masked(userSaid)
        return when (type) {
            FeedbackType.Suggestion -> Feedback.Suggestion(named, said)
            FeedbackType.Problem -> Feedback.Problem(named, said, turnMarks)
        }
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
                "What the user wants the team to know, in one plain line spoken back to the user after \"Got it:\". Say you and " +
                    "your for the user, never I or my, such as \"the app should show your fuel economy\" or \"the app keeps " +
                    "disconnecting from your adapter\".",
            ),
        )

        fun of(arguments: Map<String, String>): FeedbackAsked? {
            val type = FeedbackType.entries.firstOrNull { it.wire == arguments[TYPE]?.trim() } ?: return null
            val summary = arguments[SUMMARY]?.trim()?.trimEnd('.', '!', '?', ' ')?.takeIf { it.isNotEmpty() } ?: return null
            return FeedbackAsked(type, summary.take(SUMMARY_CHARS))
        }
    }
}
