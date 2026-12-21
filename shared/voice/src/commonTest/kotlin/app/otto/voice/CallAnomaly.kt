package app.otto.voice

internal sealed interface CallAnomaly {
    data class TalkedOverBargeIn(val bargeInAtMs: Long, val audioAtMs: Long) : CallAnomaly

    data class UnansweredTurn(val turn: Int, val endedAtMs: Long?) : CallAnomaly

    data class DoubleReply(val turn: Int, val askedAtMs: List<Long>) : CallAnomaly

    data class Stuck(val atMs: Long, val state: CallState) : CallAnomaly
}

internal fun CallReplay.anomalies(): List<CallAnomaly> = talkedOverBargeIns() + unansweredTurns() + doubleReplies() + stuck()

private fun CallReplay.talkedOverBargeIns(): List<CallAnomaly> = events.filter { it.second == TurnEvent.BargeIn }.mapNotNull { (bargeInAtMs, _) ->
    val askedAtMs = asked.firstOrNull { it.first > bargeInAtMs }?.first
    val letGoAtMs = marks.firstOrNull { (atMs, mark) -> atMs > bargeInAtMs && mark is TurnMark.TurnLetGo }?.first
    val settledAtMs = listOfNotNull(askedAtMs, letGoAtMs).minOrNull() ?: end.atMs
    audioHandedAtMs.firstOrNull { it in (bargeInAtMs + 1) until settledAtMs }?.let { CallAnomaly.TalkedOverBargeIn(bargeInAtMs, it) }
}

private fun CallReplay.unansweredTurns(): List<CallAnomaly> {
    val askedTurns = asked.flatMap { TurnTags.turnsIn(it.second) }.toSet()
    return turns.filter { it.heardChars > 0 && it.tag !in askedTurns && !letGo(it) }.map { CallAnomaly.UnansweredTurn(it.tag, it.endedAtMs) }
}

private fun CallReplay.letGo(turn: RecordedTurn): Boolean {
    val nextStartMs = turns.firstOrNull { it.startedAtMs > turn.startedAtMs }?.startedAtMs ?: end.atMs
    return marks.any { (atMs, mark) -> mark is TurnMark.TurnLetGo && atMs >= turn.startedAtMs && atMs < nextStartMs }
}

private fun CallReplay.doubleReplies(): List<CallAnomaly> = asked
    .mapNotNull { (atMs, text) -> TurnTags.turnsIn(text).lastOrNull()?.let { it to atMs } }
    .groupBy({ it.first }, { it.second })
    .filterValues { it.size > 1 }
    .map { (turn, askedAtMs) -> CallAnomaly.DoubleReply(turn, askedAtMs) }

private fun CallReplay.stuck(): List<CallAnomaly> =
    listOfNotNull(CallAnomaly.Stuck(end.atMs, end.state).takeIf { end.state in STUCK_STATES && !end.busy })

private val STUCK_STATES = setOf(CallState.Thinking, CallState.Speaking)
