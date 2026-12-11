package app.otto.voice.gemini

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class OkHttpGeminiStream(private val client: OkHttpClient, private val key: String) : GeminiStream {
    override suspend fun warmUp() = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(HOST).head().build()).execute().close()
    }

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val call = client.newCall(request(model, body))
        coroutineScope {
            val cancelOnStop = launch(start = CoroutineStart.UNDISPATCHED) { cancelWhenStopped(call) }
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) throw GeminiFailed("$model refused: ${GeminiFailed.category(response.code.toString())}")
                    val lines = checkNotNull(response.body) { "$model answered with no body" }.source()
                    while (true) {
                        val line = lines.readUtf8Line() ?: break
                        SseEvents.event(line)?.let { emit(it) }
                    }
                }
            } finally {
                cancelOnStop.cancel()
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun cancelWhenStopped(call: Call) {
        try {
            awaitCancellation()
        } finally {
            call.cancel()
        }
    }

    private fun request(model: String, body: JsonObject) = Request.Builder()
        .url("$HOST$API/models/$model:streamGenerateContent?alt=sse")
        .header("x-goog-api-key", key)
        .post(body.toString().toRequestBody(JSON))
        .build()

    private companion object {
        const val HOST = "https://generativelanguage.googleapis.com/"
        const val API = "v1beta"
        val JSON = "application/json".toMediaType()
    }
}
