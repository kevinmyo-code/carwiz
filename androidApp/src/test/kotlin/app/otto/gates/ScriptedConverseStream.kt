package app.otto.gates

import app.otto.bedrock.ConverseStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class ScriptedConverseStream(replies: List<ByteArray>) : ConverseStream {
    private val replies = ArrayDeque(replies)
    val asked = mutableListOf<JsonObject>()

    val unused: Int get() = replies.size

    override suspend fun preconnect(url: String) = Unit

    override fun chunks(url: String, headers: Map<String, String>, body: String): Flow<ByteArray> = flow {
        asked += Json.parseToJsonElement(body).jsonObject
        emit(checkNotNull(replies.removeFirstOrNull()) { "the model was asked for more rounds than the case scripts" })
    }
}
