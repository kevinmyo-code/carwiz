package app.otto.bedrock

import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow

class FakeModelLink(private val chunks: List<ByteArray>, private val beforeEachChunk: () -> Unit = {}) : ModelLink {
    class Asked(val url: String, val headers: Map<String, String>, val body: String)

    val asked = mutableListOf<Asked>()
    val preconnected = mutableListOf<String>()
    var refusal: ModelLinkRefused? = null

    override suspend fun preconnect(url: String) {
        preconnected += url
    }

    override fun chunks(url: String, headers: Map<String, String>, body: String): Flow<ByteArray> = flow {
        asked += Asked(url, headers, body)
        refusal?.let { throw it }
        chunks.asFlow().collect {
            beforeEachChunk()
            emit(it)
        }
    }
}
