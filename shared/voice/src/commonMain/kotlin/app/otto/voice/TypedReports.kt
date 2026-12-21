package app.otto.voice

class TypedReports(private val box: FeedbackBox, private val log: VoiceLog) {
    suspend fun send(report: Feedback): FeedbackSent {
        val sent = box.sendOrFail(report)
        log.write(
            when (sent) {
                FeedbackSent.Sent -> "typed report sent type=${report.type.wire}"
                is FeedbackSent.Failed -> "typed report not_sent type=${report.type.wire} cause=${sent.cause}"
            },
        )
        return sent
    }

    companion object {
        fun of(type: FeedbackType, text: String): Feedback? {
            val typed = text.trim().takeIf { it.isNotEmpty() } ?: return null
            return FeedbackAsked(type, typed.take(FeedbackAsked.SUMMARY_CHARS)).feedback(typed.take(FeedbackTool.USER_SAID_CHARS), turnMarks = emptyList())
        }
    }
}
