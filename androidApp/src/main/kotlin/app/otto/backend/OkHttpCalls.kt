package app.otto.backend

import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.toJavaDuration
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class OkHttpCalls(private val client: OkHttpClient) : Http {
    override suspend fun send(request: HttpRequest): HttpAnswer {
        val call = clientFor(request).newCall(okHttp(request))
        return suspendCancellableCoroutine { answered ->
            answered.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) {
                        val answer = try {
                            response.use { answerOf(request, it) }
                        } catch (unread: IOException) {
                            return answered.resumeWithException(unread)
                        }
                        answered.resume(answer)
                    }

                    override fun onFailure(call: Call, e: IOException) = answered.resumeWithException(e)
                },
            )
        }
    }

    private fun answerOf(request: HttpRequest, response: Response): HttpAnswer = when (request.answer) {
        AnswerUse.ReadBody -> HttpAnswer(response.code, response.body?.string().orEmpty())
        AnswerUse.StatusOnly -> HttpAnswer(response.code, "")
    }

    private fun clientFor(request: HttpRequest): OkHttpClient =
        request.readTimeout?.let { client.newBuilder().readTimeout(it.toJavaDuration()).build() } ?: client

    private fun okHttp(request: HttpRequest): Request {
        val url = request.url.toHttpUrl().newBuilder().apply { request.query.forEach { (name, value) -> addQueryParameter(name, value) } }.build()
        return Request.Builder().url(url).apply {
            request.headers.forEach { (name, value) -> header(name, value) }
            when (request.method) {
                HttpMethod.Get -> get()
                HttpMethod.Post -> post(body(request.json))
                HttpMethod.Put -> put(body(request.json))
                HttpMethod.Patch -> patch(body(request.json))
                HttpMethod.Put -> put(body(request.json))
                HttpMethod.Delete -> request.json?.let { delete(body(it)) } ?: delete()
            }
        }.build()
    }

    private fun body(json: String?): RequestBody = json?.toRequestBody(JSON) ?: ByteArray(0).toRequestBody()

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
