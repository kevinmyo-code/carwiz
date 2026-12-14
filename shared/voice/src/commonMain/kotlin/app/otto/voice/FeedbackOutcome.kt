package app.otto.voice

internal object FeedbackOutcome {
    const val SENT =
        "Sent: the team has it. Tell the user in a few words that it is sent. The team reads feedback but does not reply, " +
            "so never say anyone will get back to them."
    const val NOT_SENT = "Not sent: the feedback did not reach the team, and the user was told so in the line below."

    fun of(sent: FeedbackSent): ToolOutcome = when (sent) {
        FeedbackSent.Sent -> ToolOutcome.Told(SENT)
        is FeedbackSent.Failed -> ToolOutcome.Apology(OttoBrief.FEEDBACK_NOT_SENT, NOT_SENT)
    }
}
