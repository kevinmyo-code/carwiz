package app.otto.backend

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class BackendConsultant(private val client: OkHttpClient, backend: String) : Consultant {
    private val consults = "${backend.trimEnd('/')}/consults"

    override suspend fun consult(request: ConsultRequest): ConsultReply {
        val call = client.newCall(Request.Builder().url(consults).post(body(request).toString().toRequestBody(JSON)).build())
        return suspendCancellableCoroutine { answered ->
            answered.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) = answered.resume(response.use { reply(it.code, it.body?.string().orEmpty()) })

                    override fun onFailure(call: Call, e: IOException) = answered.resumeWithException(e)
                },
            )
        }
    }

    private fun body(request: ConsultRequest): JsonObject = buildJsonObject {
        put("why", request.why.wire)
        put("question", request.question)
        put("car", request.car)
        put("codes", buildJsonArray { request.codes.forEach { add(JsonPrimitive(it)) } })
        put("facts", request.facts)
    }

    private fun reply(code: Int, body: String): ConsultReply = when (code) {
        in ANSWERED -> answer(code, body)
        DAILY_CAP -> ConsultReply.DailyCapReached
        STILL_RUNNING -> ConsultReply.StillRunning
        else -> ConsultReply.Failed("the backend answered $code")
    }

    private fun answer(code: Int, body: String): ConsultReply {
        val reply = try {
            Json.parseToJsonElement(body).jsonObject
        } catch (unreadable: SerializationException) {
            return ConsultReply.Failed("the backend answered $code with unreadable JSON: ${unreadable.message}")
        } catch (notAnObject: IllegalArgumentException) {
            return ConsultReply.Failed("the backend answered $code with JSON that is not an object")
        }
        val answer = reply["answer"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return ConsultReply.Failed("the backend answered $code with no answer")
        return ConsultReply.Answered(answer, reused = reply["reused"]?.jsonPrimitive?.booleanOrNull == true)
    }

    private companion object {
        val ANSWERED = setOf(200, 201)
        const val DAILY_CAP = 429
        const val STILL_RUNNING = 409
        val JSON = "application/json".toMediaType()
    }
}
