package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException

fun interface FeedbackBox {
    suspend fun send(feedback: Feedback): FeedbackSent
}

sealed interface FeedbackSent {
    data object Sent : FeedbackSent

    data class Failed(val cause: String) : FeedbackSent
}

suspend fun FeedbackBox.sendOrFail(feedback: Feedback): FeedbackSent = try {
    send(feedback)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failed: Exception) {
    FeedbackSent.Failed(failed::class.simpleName ?: "Exception")
}
