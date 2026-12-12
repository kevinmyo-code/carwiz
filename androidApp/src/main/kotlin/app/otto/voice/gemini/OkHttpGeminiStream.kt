package app.otto.voice.gemini

import app.otto.voice.VoiceLog
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.JsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class OkHttpGeminiStream(private val client: OkHttpClient, private val route: GeminiRoute, private val log: VoiceLog) : GeminiStream {
    @Volatile
    private var turn: String? = null

    override fun startTurn(turn: String) {
        this.turn = turn
    }

    override suspend fun warmUp() {
        val call = client.newCall(Request.Builder().url(route.warmUpUrl).head().build())
        suspendCancellableCoroutine { answered ->
            answered.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) {
                        response.close()
                        answered.resume(Unit)
                    }

                    override fun onFailure(call: Call, e: IOException) = answered.resumeWithException(e)
                },
            )
        }
    }

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val call = client.newCall(request(model, body))
        coroutineScope {
            val cancelOnStop = launch(start = CoroutineStart.UNDISPATCHED) { cancelWhenStopped(call) }
            try {
                read(call, model)
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                throw e
            } finally {
                cancelOnStop.cancel()
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun FlowCollector<JsonObject>.read(call: Call, model: String) = call.execute().use { response ->
        val timing = CallTiming(model, response)
        try {
            if (!response.isSuccessful) throw GeminiFailed("$model refused: ${GeminiFailed.category(response.code.toString())}")
            val lines = checkNotNull(response.body) { "$model answered with no body" }.source()
            while (true) {
                val line = lines.readUtf8Line() ?: break
                SseEvents.event(line)?.let {
                    timing.event()
                    emit(it)
                }
            }
        } finally {
            log.write(timing.line())
        }
    }

    private suspend fun cancelWhenStopped(call: Call) {
        try {
            awaitCancellation()
        } finally {
            call.cancel()
        }
    }

    private fun request(model: String, body: JsonObject) = Request.Builder().url(route.streamUrl(model))
        .apply { route.headers(turn).forEach { (name, value) -> header(name, value) } }
        .post(body.toString().toRequestBody(JSON))
        .build()

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
