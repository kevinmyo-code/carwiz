package app.otto.gates

import app.otto.gemini.GeminiStream
import app.otto.gemini.GeminiTurn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject

class ScriptedGeminiStream(replies: List<JsonObject>) : GeminiStream {
    private val replies = ArrayDeque(replies)
    val asked = mutableListOf<JsonObject>()

    val unused: Int get() = replies.size

    override suspend fun warmUp(): Int = NO_CONTENT

    override fun startTurn(turn: GeminiTurn) = Unit

    override suspend fun countTurn() = Unit

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        asked += body
        emit(checkNotNull(replies.removeFirstOrNull()) { "the model was asked for more rounds than the case scripts" })
    }

    private companion object {
        const val NO_CONTENT = 204
    }
}
