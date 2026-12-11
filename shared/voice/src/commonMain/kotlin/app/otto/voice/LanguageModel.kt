package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface LanguageModel {
    suspend fun warmUp(recall: Recall)

    fun stream(conversation: List<ModelMessage>): Flow<ModelEvent>
}
