package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

class FeedbackTool(private val box: FeedbackBox, private val marks: RecentTurnMarks, private val log: VoiceLog) {
    private var askedOnTurn: Int? = null
    private var waiting: ReadBack? = null

    fun admit(call: ModelEvent.ToolCall, turn: Int, userSaid: String?): ToolOutcome {
        if (askedOnTurn == turn) return refused(FeedbackRefusal.TurnCapReached)
        val asked = FeedbackAsked.of(call.arguments) ?: return refused(FeedbackRefusal.NotValid)
        val said = userSaid?.trim()?.takeIf { it.isNotEmpty() } ?: return refused(FeedbackRefusal.NoWords)
        askedOnTurn = turn
        return ToolOutcome.ReadBack(asked.feedback(said.take(USER_SAID_CHARS), marks.lastTurns()))
    }

    fun readBack(turn: Int, feedback: Feedback) {
        waiting = ReadBack(turn, feedback)
        log.write("feedback read_back type=${feedback.type.wire}")
    }

    fun interrupted() {
        if (waiting == null) return
        waiting = null
        log.write("feedback voided")
    }

    internal fun answered(turn: Int, userSaid: String?): AnsweredYes? {
        val readBack = waiting ?: return null
        waiting = null
        if (readBack.turn == turn - 1 && PlainYes.SendFeedback.heard(userSaid)) return AnsweredYes(FeedbackOutcome.READ_BACK, OttoBrief.SENDING_IT) { send(readBack.feedback) }
        log.write("feedback dropped")
        return null
    }

    private suspend fun send(feedback: Feedback): Settled {
        val sent = sending(feedback)
        log.write(
            when (sent) {
                FeedbackSent.Sent -> "feedback sent type=${feedback.type.wire}"
                is FeedbackSent.Failed -> "feedback not_sent type=${feedback.type.wire} cause=${sent.cause}"
            },
        )
        return Settled(FeedbackOutcome.result(sent), FeedbackOutcome.line(sent))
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

    private data class ReadBack(val turn: Int, val feedback: Feedback)

    companion object {
        const val USER_SAID_CHARS = 2_000
        private val SEND_WITHIN = (TOOL_TIMEOUT_MS - 2_000).milliseconds
        private const val TIMED_OUT = "timed_out"
    }
}
