package app.otto.sims

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class ScriptedModel(rounds: List<List<ModelEvent>>) : LanguageModel {
    private val rounds = ArrayDeque(rounds)

    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> =
        flowOf(*checkNotNull(rounds.removeFirstOrNull()) { "the model was asked for more rounds than the test scripts" }.toTypedArray())
}
