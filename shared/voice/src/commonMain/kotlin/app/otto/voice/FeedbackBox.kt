package app.otto.voice

fun interface FeedbackBox {
    suspend fun send(feedback: Feedback): FeedbackSent
}

sealed interface FeedbackSent {
    data object Sent : FeedbackSent

    data class Failed(val cause: String) : FeedbackSent
}
