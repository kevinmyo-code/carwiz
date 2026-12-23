package app.otto.voicetest

import app.otto.voice.BodyPacking
import app.otto.voice.ModelLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow

class FakeModelLink(private val chunks: List<ByteArray>, private val beforeEachChunk: () -> Unit = {}) : ModelLink {
    class Asked(val url: String, val headers: Map<String, String>, val body: String, val packing: BodyPacking)

    val asked = mutableListOf<Asked>()
    val preconnected = mutableListOf<String>()
    var failure: Exception? = null
    var beforePreconnect: suspend () -> Unit = {}

    override suspend fun preconnect(url: String) {
        beforePreconnect()
        failure?.let { throw it }
        preconnected += url
    }

    override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> = flow {
        asked += Asked(url, headers, body, packing)
        failure?.let { throw it }
        chunks.asFlow().collect {
            beforeEachChunk()
            emit(it)
        }
    }
}
