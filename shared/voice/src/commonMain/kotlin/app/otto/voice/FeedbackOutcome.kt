package app.otto.voice

internal object FeedbackOutcome {
    const val READ_BACK =
        "(not sent yet: the summary was read back to the user in the line below, with the question whether to send it. The app sends " +
            "it only if their next turn is a plain yes, and then tells them so itself. If they say no, tell them in a few words that " +
            "nothing was sent.)"

    fun line(sent: FeedbackSent): String = when (sent) {
        FeedbackSent.Sent -> OttoBrief.FEEDBACK_SENT
        is FeedbackSent.Failed -> OttoBrief.FEEDBACK_NOT_SENT
    }
}
