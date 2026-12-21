package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface LanguageModel {
    suspend fun warmUp()

    suspend fun prime(start: PromptStart) = Unit

    fun stream(request: ModelRequest): Flow<ModelEvent>
}
