package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

interface Answerer {
    val lookingUp: Boolean get() = false

    suspend fun warmUp()

    suspend fun prime() = Unit

    suspend fun opening(): Opening

    fun said(words: String)

    fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation?

    fun answer(turn: ModelMessage.FromUser, speculation: Speculation? = null): Flow<ReplyText>

    fun answers(turn: ModelMessage.AppNoticed): Boolean

    fun interrupted()

    fun runToolsIn(call: CoroutineScope, back: () -> Unit) {}

    fun heard(turn: ModelMessage.FromUser, spokenChars: Int, heardChars: Int = spokenChars)

    fun played(turn: ModelMessage.FromUser, heardChars: Int)
}
