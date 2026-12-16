package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface LanguageModel {
    suspend fun warmUp()

    fun stream(request: ModelRequest): Flow<ModelEvent>
}
