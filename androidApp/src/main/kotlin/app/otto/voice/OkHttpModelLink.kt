package app.otto.voice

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
import okio.Buffer
import okio.ByteString
import okio.GzipSink
import okio.buffer

class OkHttpModelLink(private val client: OkHttpClient) : ModelLink {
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

    override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> = flow {
        val request = Request.Builder().url(url).apply { headers.forEach { (name, value) -> header(name, value) } }.carrying(body, packing).build()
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
                    if (!response.isSuccessful) throw ModelLinkRefused(response.code, response.peekBody(ModelLinkRefused.BODY_CHARS.toLong()).string())
                    val source = checkNotNull(response.body) { "the model's server answered with no body" }.source()
                    val buffer = Buffer()
                    while (source.read(buffer, READ_BYTES) != -1L) emit(buffer.readByteArray())
                }
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                throw e
            } finally {
                cancelOnStop.cancel()
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun Request.Builder.carrying(body: String, packing: BodyPacking): Request.Builder = when (packing) {
        BodyPacking.Plain -> post(body.toRequestBody(JSON))
        BodyPacking.Gzip -> header("Content-Encoding", "gzip").post(gzipped(body).toRequestBody(JSON))
    }

    private fun gzipped(text: String): ByteString {
        val packed = Buffer()
        GzipSink(packed).buffer().use { it.writeUtf8(text) }
        return packed.readByteString()
    }

    private companion object {
        const val READ_BYTES = 8_192L
        val JSON = "application/json".toMediaType()
    }
}
