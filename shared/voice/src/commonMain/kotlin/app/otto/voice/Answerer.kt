package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

interface Answerer {
    suspend fun warmUp(recall: Recall)

    fun openingQuestion(): String?

    fun asked(question: String)

    fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation?

    fun answer(turn: ModelMessage.FromUser, speculation: Speculation? = null): Flow<String>
}
