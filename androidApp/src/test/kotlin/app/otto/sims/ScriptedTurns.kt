package app.otto.sims

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class ScriptedTurns(scenario: SimScenario) : LanguageModel {
    private val turns = scenario.turns.map { ArrayDeque(checkNotNull(it.scripted) { "scenario ${scenario.name} scripts no model rounds" }) }

    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val turn = request.conversation.count { it is ModelMessage.UserSaid || it is ModelMessage.UserShowed } - 1
        val rounds = checkNotNull(turns.getOrNull(turn)) { "the model was asked about turn ${turn + 1}, which the scenario lacks" }
        return flowOf(*checkNotNull(rounds.removeFirstOrNull()) { "the model was asked for more rounds in turn ${turn + 1} than the scenario scripts, after ${request.conversation.takeLast(SHOWN)}" }.toTypedArray())
    }

    private companion object {
        const val SHOWN = 4
    }

    fun unplayed(): List<String> = turns.mapIndexedNotNull { index, rounds -> "turn ${index + 1} left ${rounds.size} scripted rounds unplayed".takeIf { rounds.isNotEmpty() } }
}
