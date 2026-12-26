package app.otto.gates

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelRequest
import app.otto.voice.ToolCallPieces
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ScriptedModel(rounds: List<GateRound.ByModel>) : LanguageModel {
    private val rounds = ArrayDeque(rounds)
    var last: ModelRequest? = null
        private set

    val unused: Int get() = rounds.size

    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        last = request
        emitAll(reply(checkNotNull(rounds.removeFirstOrNull()) { "the model was asked for more rounds than the case scripts" }).asFlow())
    }

    private fun reply(round: GateRound.ByModel): List<ModelEvent> = when (round) {
        is GateRound.Said -> listOf(ModelEvent.Text(round.text), ModelEvent.Finished(ModelFinish.Stop))
        is GateRound.Called -> round.calls.map { ModelEvent.ToolCallStarted } + called(round.calls)
    }

    private fun called(calls: List<GateCall>): List<ModelEvent> {
        val pieces = ToolCallPieces()
        calls.forEachIndexed { block, call ->
            pieces.start(block, call.tool)
            pieces.add(block, call.args.toString())
        }
        return pieces.finish(ModelFinish.Stop)
    }
}
