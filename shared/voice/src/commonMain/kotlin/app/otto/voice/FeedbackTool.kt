package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

class FeedbackTool(private val box: FeedbackBox, private val marks: RecentTurnMarks, private val log: VoiceLog) {
    suspend fun send(call: ModelEvent.ToolCall, turn: FeedbackTurn): ToolOutcome {
        val asked = FeedbackAsked.of(call.arguments) ?: return refused(FeedbackRefusal.NotValid)
        FeedbackRefusal.of(turn)?.let { return refused(it) }
        val feedback = asked.feedback(turn.userWords, marks.lastTurns())
        val sent = sending(feedback)
        log.write(
            when (sent) {
                FeedbackSent.Sent -> "feedback sent type=${feedback.type.wire}"
                is FeedbackSent.Failed -> "feedback not_sent type=${feedback.type.wire} cause=${sent.cause}"
            },
        )
        return FeedbackOutcome.of(sent)
    }

    private fun refused(refusal: FeedbackRefusal): ToolOutcome {
        log.write("feedback refused reason=${refusal.wire}")
        return ToolOutcome.Told(refusal.told)
    }

    private suspend fun sending(feedback: Feedback): FeedbackSent = try {
        withTimeoutOrNull(SEND_WITHIN) { box.send(feedback) } ?: FeedbackSent.Failed(TIMED_OUT)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        FeedbackSent.Failed(failed::class.simpleName ?: "Exception")
    }

    private companion object {
        val SEND_WITHIN = (TOOL_TIMEOUT_MS - 2_000).milliseconds
        const val TIMED_OUT = "timed_out"
    }
}
