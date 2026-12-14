package app.otto.backend

import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class BackendFeedbackBox(private val client: OkHttpClient, backend: String, private val appVersion: String) : FeedbackBox {
    private val feedback = "${backend.trimEnd('/')}/feedback"

    override suspend fun send(feedback: Feedback): FeedbackSent {
        val call = client.newCall(Request.Builder().url(this.feedback).post(body(feedback).toString().toRequestBody(JSON)).build())
        return suspendCancellableCoroutine { answered ->
            answered.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) = answered.resume(response.use { sent(it.code) })

                    override fun onFailure(call: Call, e: IOException) = answered.resume(FeedbackSent.Failed("the request failed with ${e::class.simpleName}"))
                },
            )
        }
    }

    private fun body(feedback: Feedback): JsonObject = buildJsonObject {
        put("type", feedback.type.wire)
        put("summary", feedback.summary)
        put("user_words", strings(feedback.userWords))
        put("app_version", appVersion)
        put("platform", PLATFORM)
        if (feedback is Feedback.Problem) put("turn_marks", JsonArray(feedback.turnMarks.map(::strings)))
    }

    private fun strings(values: List<String>) = JsonArray(values.map(::JsonPrimitive))

    private fun sent(code: Int): FeedbackSent = if (code == CREATED) FeedbackSent.Sent else FeedbackSent.Failed("the backend answered $code")

    private companion object {
        const val CREATED = 201
        const val PLATFORM = "android"
        val JSON = "application/json".toMediaType()
    }
}
