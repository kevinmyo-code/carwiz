package app.otto.voice

import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.TimeZone

class LiveTools(
    tools: CarTools,
    issues: KnownIssues,
    timer: TurnTimer,
    consultant: Consultant,
    log: VoiceLog,
    private val feedback: FeedbackTool,
    zone: () -> TimeZone,
    watch: DriveCallWatch,
    cards: CallCards,
    private val facts: LiveFacts,
    private val confirmations: SaveConfirmations,
) {
    private val consult = ConsultTool(consultant, tools, issues, log, zone)
    private val clearCodes = ClearCodesTool(tools, log)
    private val answers = ToolAnswers(tools, issues, timer, consult, feedback, watch, cards, clearCodes)

    suspend fun run(call: LiveEvent.ToolCall, turn: UserTurn): ToolReply {
        val asked = ModelEvent.ToolCall(call.name, call.arguments)
        val reply = yesTo(asked, turn)?.run()?.let { ToolReply(it.result, it.line) } ?: answered(asked, turn)
        return reply.copy(facts = facts.changed())
    }

    fun interrupted() {
        consult.interrupted()
        feedback.interrupted()
        clearCodes.interrupted()
    }

    private fun yesTo(call: ModelEvent.ToolCall, turn: UserTurn): AnsweredYes? = when (call.name) {
        OttoTool.ClearCodes.toolName -> clearCodes.answered(turn.count, turn.said)
        OttoTool.SendFeedback.toolName -> feedback.answered(turn.count, turn.said)
        else -> null
    }

    private suspend fun answered(call: ModelEvent.ToolCall, turn: UserTurn): ToolReply = coroutineScope {
        when (val outcome = answers.start(this, call, turn.ottoSpoke, turn.count, turn.said, turn.lines).outcome.await()) {
            is ToolOutcome.Told -> ToolReply(outcome.result)
            is ToolOutcome.Saved -> ToolReply(outcome.result, confirmations.line(listOf(outcome.save), TurnWords.of(turn.ottoSpoke)))
            is ToolOutcome.Apology -> ToolReply(outcome.result, outcome.line)
            is ToolOutcome.Offer -> ToolReply(outcome.result, outcome.line).also { consult.offered(turn.count, outcome.ground) }
            ToolOutcome.ClearAsk -> askedYes(ToolOutcome.ClearAsk, OttoTool.ClearCodes).also { clearCodes.asked(turn.count) }
            is ToolOutcome.ReadBack -> askedYes(outcome, OttoTool.SendFeedback).also { feedback.readBack(turn.count, outcome.feedback) }
        }
    }

    private fun askedYes(outcome: ToolOutcome.Spoken, tool: OttoTool): ToolReply = ToolReply(outcome.result + LivePrompts.callAgainOnYes(tool), outcome.line)
}
