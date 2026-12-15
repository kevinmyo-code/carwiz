package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface LanguageModel {
    suspend fun warmUp(memory: Memory)

    fun stream(request: ModelRequest): Flow<ModelEvent>
}
