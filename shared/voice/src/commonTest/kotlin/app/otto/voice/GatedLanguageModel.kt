package app.otto.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class GatedLanguageModel(private val rounds: List<List<ModelEvent>>, private val gatedFrom: Int = 1) : LanguageModel {
    val asked = mutableListOf<ModelRequest>()
    val gate = CompletableDeferred<Unit>()

    override suspend fun warmUp(memory: Memory) = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        val round = asked.size
        asked += request
        if (round >= gatedFrom) gate.await()
        rounds[round % rounds.size].forEach { emit(it) }
    }
}
