package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

interface Answerer {
    suspend fun warmUp(memory: Memory)

    fun opening(): Opening

    fun asked(question: String)

    fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation?

    fun answer(turn: ModelMessage.FromUser, speculation: Speculation? = null): Flow<ReplyText>

    fun answers(turn: ModelMessage.AppNoticed): Boolean

    fun interrupted()

    fun heard(turn: ModelMessage.FromUser, spokenChars: Int, heardChars: Int = spokenChars)
}
