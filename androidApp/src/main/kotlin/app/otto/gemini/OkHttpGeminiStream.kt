package app.otto.gemini

import app.otto.voice.SseEvents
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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

class OkHttpGeminiStream(private val client: OkHttpClient, private val route: GeminiStreamRoute, private val log: VoiceLog) : GeminiStream {
    @Volatile
    private var turn: GeminiTurn? = null

    @Volatile
    private var counted: String? = null

    override fun startTurn(turn: GeminiTurn) {
        this.turn = turn
    }

    override suspend fun warmUp(): Int = send(Request.Builder().url(route.warmUpUrl()).head().build()).status

    override suspend fun countTurn() {
        val url = route.turnCountUrl ?: return
        val asked = checkNotNull(turn) { "a turn was counted before one started" }
        if (asked.id == counted) return
        val answer = send(Request.Builder().url(url).post(GeminiRoute.turnCountBody(asked.id).toRequestBody(JSON)).build())
        log.write("turn_count status=${answer.status}")
        if (answer.status !in OK) throw GeminiRefusal.of("turn count", answer.status, answer.body)
        counted = asked.id
    }

    override fun events(model: String, body: JsonObject): Flow<JsonObject> = answer(model, body)
        .map<JsonObject, Delivery> { Delivery.Event(it) }
        .catch { emit(Delivery.Failed(it)) }
        .flowOn(Dispatchers.IO)
        .map { delivery ->
            when (delivery) {
                is Delivery.Event -> delivery.event
                is Delivery.Failed -> throw delivery.cause
            }
        }

    private fun answer(model: String, body: JsonObject): Flow<JsonObject> = flow {
        val asked = turn
        val call = client.newCall(request(model, body, asked))
        coroutineScope {
            val cancelOnStop = launch(start = CoroutineStart.UNDISPATCHED) { cancelWhenStopped(call) }
            try {
                read(call, model, asked)
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                throw e
            } finally {
                cancelOnStop.cancel()
            }
        }
    }

    private suspend fun send(request: Request): Answer {
        val call = client.newCall(request)
        return suspendCancellableCoroutine { answered ->
            answered.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) = response.use { answered.resume(Answer(it.code, it.body?.string().orEmpty())) }

                    override fun onFailure(call: Call, e: IOException) = answered.resumeWithException(e)
                },
            )
        }
    }

    private suspend fun FlowCollector<JsonObject>.read(call: Call, model: String, asked: GeminiTurn?) {
        val askedAtMs = System.currentTimeMillis()
        call.execute().use { response -> readAnswer(response, CallTiming(model, response, askedAtMs), model, asked) }
    }

    private suspend fun FlowCollector<JsonObject>.readAnswer(response: Response, timing: CallTiming, model: String, asked: GeminiTurn?) {
        try {
            if (!response.isSuccessful) throw GeminiRefusal.of(model, response.code, response.peekBody(GeminiRefusal.BODY_BYTES).string())
            counted = asked?.id
            val lines = checkNotNull(response.body) { "$model answered with no body" }.source()
            while (true) {
                val line = lines.readUtf8Line() ?: break
                SseEvents.event(line)?.let {
                    timing.event(it)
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

    private suspend fun request(model: String, body: JsonObject, asked: GeminiTurn?): Request {
        val target = route.call(model, asked)
        return Request.Builder().url(target.url)
            .apply { target.headers.forEach { (name, value) -> header(name, value) } }
            .post(body.toString().toRequestBody(JSON))
            .build()
    }

    private class Answer(val status: Int, val body: String)

    private sealed interface Delivery {
        class Event(val event: JsonObject) : Delivery

        class Failed(val cause: Throwable) : Delivery
    }

    private companion object {
        val JSON = "application/json".toMediaType()
        val OK = 200..299
    }
}
