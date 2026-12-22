package app.otto.sims

import app.otto.voice.Answerer
import app.otto.voice.ModelMessage
import app.otto.voice.Opening
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class SimTalk(
    private val scenario: SimScenario,
    private val answerer: Answerer,
    private val model: RecordedModel,
    background: CoroutineScope,
    private val play: suspend (List<SimStep>) -> Unit,
) {
    private val lookupsBack = Channel<Unit>(Channel.UNLIMITED)

    init {
        answerer.runToolsIn(background) { lookupsBack.trySend(Unit) }
    }

    suspend fun talk(): SimRecord {
        answerer.warmUp()
        val opening = (answerer.opening() as? Opening.OttoAsks)?.question?.also(answerer::said)
        val turns = mutableListOf<SimTurnRecord>()
        var unheard: String? = null
        for (turn in scenario.turns) {
            play(turn.carDoes)
            if (turn.afterLookup) withTimeoutOrNull(LOOKUP_WITHIN) { lookupsBack.receive() } ?: error("no lookup came back within $LOOKUP_WITHIN for a turn marked after_lookup")
            model.turnStarted()
            val message = message(turn.said)
            val spoken = withTimeout(TURN_WITHIN) { answerer.answer(message).toList() }.joinToString("") { it.words }
            turn.interruptAfterChars?.let { cut ->
                answerer.interrupted()
                answerer.heard(message, cut)
            }
            val reply = spoken.trim()
            val calls = model.calls()
            val seen = TurnSeen(reply, calls.map { it.name }, model.answers(), model.facts(), model.toldBack())
            val failure = turn.expect.failure(seen) ?: unheard?.let(::toldUnheard)
            turns += SimTurnRecord(said(turn.said), reply, calls, seen.answers, failure)
            unheard = turn.interruptAfterChars?.let { cut -> spoken.drop(cut).trim().take(UNHEARD_SHOWN).takeIf(String::isNotEmpty) }
        }
        return SimRecord(opening, turns, emptyList())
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
        const val UNHEARD_SHOWN = 24
    }
}
