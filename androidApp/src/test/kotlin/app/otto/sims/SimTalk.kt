package app.otto.sims

import app.otto.voice.Answerer
import app.otto.voice.CONSULT_TIMEOUT_MS
import app.otto.voice.ModelMessage
import app.otto.voice.Opening
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class SimTalk(
    private val owner: Owner,
    private val answerer: Answerer,
    private val model: RecordedModel,
    private val consultant: RecordedConsultant,
    background: CoroutineScope,
    private val play: suspend (List<SimStep>) -> Unit,
) {
    private val lookupsBack = Channel<Unit>(Channel.UNLIMITED)

    init {
        answerer.runToolsIn(background) { lookupsBack.trySend(Unit) }
    }

    suspend fun talk(afterTurn: suspend (SimRecord) -> Unit): SimRecord {
        answerer.warmUp()
        val opening = (answerer.opening() as? Opening.OttoAsks)?.question?.also(answerer::said)
        var record = SimRecord(opening, emptyList(), emptyList())
        var ottoSaid = opening
        var unheard: String? = null
        while (true) {
            val turn = owner.next(ottoSaid) ?: return record
            val spoken = spoken(turn)
            val reply = spoken.trim()
            record = record.copy(turns = record.turns + recorded(turn, reply, unheard), consults = consultant.consults())
            afterTurn(record)
            ottoSaid = reply
            unheard = turn.interruptAfterChars?.let { cut -> spoken.drop(cut).trim().take(UNHEARD_SHOWN).takeIf(String::isNotEmpty) }
        }
    }

    private suspend fun spoken(turn: SimTurn): String {
        play(turn.carDoes)
        if (turn.afterLookup) withTimeoutOrNull(LOOKUP_WITHIN) { lookupsBack.receive() } ?: error("no lookup came back within $LOOKUP_WITHIN for a turn marked after_lookup")
        model.turnStarted()
        val message = message(turn.said)
        val spoken = answered(message)
        turn.interruptAfterChars?.let { cut ->
            answerer.interrupted()
            answerer.heard(message, cut)
        }
        return if (owner.waitsForLookups) spoken + lateLookup() else spoken
    }

    private suspend fun lateLookup(): String {
        withTimeoutOrNull(CONSULT_WITHIN) { while (consultant.running) lookupsBack.receive() } ?: error("the deeper look never came back within $CONSULT_WITHIN")
        return if (answerer.answers(ModelMessage.AppNoticed.ToolsBack)) "\n" + answered(ModelMessage.AppNoticed.ToolsBack) else ""
    }

    private suspend fun answered(message: ModelMessage.FromUser): String = withTimeout(TURN_WITHIN) { answerer.answer(message).toList() }.joinToString("") { it.words }

    private fun recorded(turn: SimTurn, reply: String, unheard: String?): SimTurnRecord {
        val calls = model.calls()
        val seen = TurnSeen(reply, calls.map { it.name }, model.answers(), model.facts(), model.toldBack())
        return SimTurnRecord(said(turn.said), reply, calls, seen.answers, turn.expect.failure(seen) ?: unheard?.let(::toldUnheard))
    }

    private fun toldUnheard(unheard: String): String? =
        "the model was told \"$unheard\", which the user cut off".takeIf { model.ottoSaidBeforeTurn().any { unheard in it } }

    private fun message(said: SimSaid): ModelMessage.FromUser = when (said) {
        is SimSaid.Words -> ModelMessage.UserSaid(said.text)
        is SimSaid.Photo -> ModelMessage.UserShowed(Photo(said.file.readBytes(), PhotoType.Jpeg))
    }

    private fun said(said: SimSaid): String = when (said) {
        is SimSaid.Words -> said.text
        is SimSaid.Photo -> "[photo ${said.file.name}]"
    }

    private companion object {
        val TURN_WITHIN = 120.seconds
        val LOOKUP_WITHIN = 30.seconds
        val CONSULT_WITHIN = CONSULT_TIMEOUT_MS.milliseconds + 5.seconds
        const val UNHEARD_SHOWN = 24
    }
}
