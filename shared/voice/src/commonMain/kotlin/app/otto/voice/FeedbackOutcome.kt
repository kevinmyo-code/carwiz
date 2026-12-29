package app.otto.voice

internal object FeedbackOutcome {
    const val READ_BACK =
        "(not sent yet: the summary was read back to the user in the line below, with the question whether to send it. " +
            "The user's answer decides it.)"

    const val SENT = "Sent: the user said yes, and the team has it. The team reads feedback but does not reply."
    const val SAVED =
        "Saved on the phone, not with the team yet: there was no connection. The app sends it by itself later, so never call this tool again for it."
    val NOT_SENT = "Not sent. If the user still wants it sent, call ${OttoTool.SendFeedback.toolName} again."
    val FAILED =
        "Not sent: it did not reach the team, and the user was told so. If they still want it sent, call ${OttoTool.SendFeedback.toolName} again."

    val QUESTION = YesQuestion(
        asked = READ_BACK,
        unanswered = NOT_SENT,
        underWay = "Being sent now: the user said yes. The app gives you the result once it is known. Until then, never say that it was sent or that " +
            "it was not, and never call ${OttoTool.SendFeedback.toolName} again for it.",
    )

    fun result(sent: FeedbackSent): String = when (sent) {
        FeedbackSent.Sent -> SENT
        FeedbackSent.Saved -> SAVED
        is FeedbackSent.Failed -> FAILED
    }

    fun line(sent: FeedbackSent): String = when (sent) {
        FeedbackSent.Sent -> OttoBrief.FEEDBACK_SENT
        FeedbackSent.Saved -> OttoBrief.FEEDBACK_SAVED
        is FeedbackSent.Failed -> OttoBrief.FEEDBACK_NOT_SENT
    }
}
