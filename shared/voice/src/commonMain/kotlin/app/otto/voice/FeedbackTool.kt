package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

class FeedbackTool(private val box: FeedbackBox, private val marks: RecentTurnMarks, private val log: VoiceLog) {
    private var askedOnTurn: Int? = null
    private var waiting: ReadBack? = null
    private var awaitsProblem = false
    private val talk = ReportTalk()

    fun admit(call: ModelEvent.ToolCall, turn: Int, userSaid: String?): ToolOutcome {
        if (askedOnTurn == turn) return refused(FeedbackRefusal.TurnCapReached)
        val asked = FeedbackAsked.of(call.arguments) ?: return refused(FeedbackRefusal.NotValid)
        if (userSaid.isNullOrBlank()) return refused(FeedbackRefusal.NoWords)
        askedOnTurn = turn
        return ToolOutcome.ReadBack(asked.feedback(talk.text(), marks.lastTurns()))
    }

    fun readBack(turn: Int, feedback: Feedback) {
        waiting = ReadBack(turn, feedback)
        log.write("feedback read_back type=${feedback.type.wire}")
    }

    fun interrupted() {
        val cut = waiting?.takeIf { it.asking == Asking.Heard } ?: return
        waiting = cut.copy(asking = Asking.TalkedOver)
        log.write("feedback talked_over")
    }

    fun voided() {
        val asked = waiting?.takeIf { it.asking != Asking.Over } ?: return
        waiting = asked.copy(asking = Asking.Over)
        log.write("feedback question_over")
    }

    fun appSpoke() {
        awaitsProblem = false
        voided()
    }

    internal fun summarizes(turn: Int, userSaid: String): Boolean = judge(turn, userSaid) == Verdict.Summarize

    internal fun next(turn: Int, userSaid: String?): ReportStep {
        val said = userSaid?.trim()?.takeIf { it.isNotEmpty() } ?: return ReportStep.None
        val verdict = judge(turn, said)
        if (verdict != Verdict.StillThinking) awaitsProblem = false
        return when (verdict) {
            Verdict.Open -> {
                waiting = null
                awaitsProblem = true
                talk.open()
                log.write("feedback opened")
                ReportStep.Say(OttoBrief.REPORT_ASK)
            }
            Verdict.Summarize -> ReportStep.Summarize.also { talk.add(said) }
            Verdict.Send -> send(checkNotNull(waiting).feedback)
            Verdict.AskAgain -> {
                val asked = checkNotNull(waiting)
                waiting = asked.copy(turn = turn, asking = Asking.Heard)
                ReportStep.Say(asked.feedback.readBack)
            }
            Verdict.Drop -> {
                waiting = null
                talk.close()
                log.write("feedback dropped")
                ReportStep.Say(OttoBrief.REPORT_DROPPED, dropped = true)
            }
            Verdict.StillThinking, Verdict.GoesBy -> ReportStep.None.also { talk.add(said) }
        }
    }

    private fun judge(turn: Int, said: String): Verdict {
        if (ReportWords.asksToReport(said)) return Verdict.Open
        val answer = ReportWords.answer(said)
        val asked = waiting ?: return if (awaitsProblem) problemIn(answer) else Verdict.GoesBy
        if (answer == ReportAnswer.Send) return Verdict.Send
        if (asked.turn != turn - 1 || asked.asking == Asking.Over) return Verdict.GoesBy
        return when (answer) {
            ReportAnswer.Yes -> if (asked.asking == Asking.Heard) Verdict.Send else Verdict.AskAgain
            ReportAnswer.No -> Verdict.Drop
            ReportAnswer.Correction -> Verdict.Summarize
            else -> Verdict.GoesBy
        }
    }

    private fun problemIn(answer: ReportAnswer): Verdict = when (answer) {
        ReportAnswer.Hold, ReportAnswer.Yes, ReportAnswer.Send -> Verdict.StillThinking
        ReportAnswer.No -> Verdict.Drop
        ReportAnswer.Correction, ReportAnswer.Other -> Verdict.Summarize
    }

    private fun send(feedback: Feedback): ReportStep {
        waiting = null
        talk.close()
        return ReportStep.Send(
            AnsweredYes(OttoTool.SendFeedback, FeedbackOutcome.QUESTION, card = CallCard.Report(feedback, ReportState.Sending)) { sent(feedback) },
        )
    }

    private suspend fun sent(feedback: Feedback): Settled {
        val sent = withTimeoutOrNull(SEND_WITHIN) { box.sendOrFail(feedback) } ?: FeedbackSent.Failed(TIMED_OUT)
        log.write("feedback ${sent.logged(feedback.type)}")
        return Settled(FeedbackOutcome.result(sent), FeedbackOutcome.line(sent), report = CallCard.Report(feedback, ReportState.of(sent)))
    }

    private fun refused(refusal: FeedbackRefusal): ToolOutcome {
        log.write("feedback refused reason=${refusal.wire}")
        return ToolOutcome.Told(refusal.told)
    }

    private enum class Asking { Heard, TalkedOver, Over }

    private enum class Verdict { Open, StillThinking, Summarize, Send, AskAgain, Drop, GoesBy }

    private data class ReadBack(val turn: Int, val feedback: Feedback, val asking: Asking = Asking.Heard)

    companion object {
        const val USER_SAID_CHARS = 2_000
        private val SEND_WITHIN = (TOOL_TIMEOUT_MS - 2_000).milliseconds
        private const val TIMED_OUT = "timed_out"
    }
}
