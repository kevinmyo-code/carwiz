package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException

fun interface FeedbackBox {
    suspend fun send(feedback: Feedback): FeedbackSent
}

sealed interface FeedbackSent {
    fun logged(type: FeedbackType): String = when (this) {
        Sent -> "sent type=${type.wire}"
        Saved -> "saved type=${type.wire}"
        is Failed -> "not_sent type=${type.wire} cause=$cause"
    }

    data object Sent : FeedbackSent

    data object Saved : FeedbackSent

    data class Failed(val cause: String) : FeedbackSent
}

suspend fun FeedbackBox.sendOrFail(feedback: Feedback): FeedbackSent = try {
    send(feedback)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failed: Exception) {
    FeedbackSent.Failed(failed::class.simpleName ?: "Exception")
}
