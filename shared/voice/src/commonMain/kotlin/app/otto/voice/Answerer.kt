package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface Answerer {
    suspend fun warmUp(recall: Recall)

    fun answer(turn: ModelMessage.FromUser): Flow<String>
}
