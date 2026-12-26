package app.otto.voice

enum class ReportState {
    Asking,
    Sending,
    Sent,
    Saved,
    NotSent,
    ;

    companion object {
        fun of(sent: FeedbackSent): ReportState = when (sent) {
            FeedbackSent.Sent -> Sent
            FeedbackSent.Saved -> Saved
            is FeedbackSent.Failed -> NotSent
        }
    }
}
