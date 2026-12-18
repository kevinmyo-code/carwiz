package app.otto.bedrock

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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class OkHttpChatStream(private val client: OkHttpClient) : ChatStream {
    override suspend fun preconnect(url: String) {
        val call = client.newCall(Request.Builder().url(url).head().build())
        suspendCancellableCoroutine { done ->
            done.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) = response.use { done.resume(Unit) }

                    override fun onFailure(call: Call, e: IOException) = done.resumeWithException(e)
                },
            )
        }
    }

    override fun lines(url: String, headers: Map<String, String>, body: String): Flow<String> = flow {
        val request = Request.Builder().url(url).apply { headers.forEach { (name, value) -> header(name, value) } }.post(body.toRequestBody(JSON)).build()
        val call = client.newCall(request)
        coroutineScope {
            val cancelOnStop = launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    call.cancel()
                }
            }
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) throw ChatRefused(response.code, response.peekBody(ChatRefused.BODY_CHARS.toLong()).string())
                    val source = checkNotNull(response.body) { "bedrock answered with no body" }.source()
                    while (true) emit(source.readUtf8Line() ?: break)
                }
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                throw e
            } finally {
                cancelOnStop.cancel()
            }
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
