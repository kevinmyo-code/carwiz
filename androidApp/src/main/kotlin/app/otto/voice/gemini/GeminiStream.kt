package app.otto.voice.gemini

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject

interface GeminiStream {
    suspend fun warmUp()

    fun events(model: String, body: JsonObject): Flow<JsonObject>
}
