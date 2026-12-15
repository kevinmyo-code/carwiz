package app.otto.gemini

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject

interface GeminiStream {
    suspend fun warmUp(): Int

    fun startTurn(turn: GeminiTurn)

    suspend fun countTurn()

    fun events(model: String, body: JsonObject): Flow<JsonObject>
}
