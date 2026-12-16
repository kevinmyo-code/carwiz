package app.otto.backend

import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.TranscriptUploads
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toJavaDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class BackendTranscriptUploads(
    private val withInstall: OkHttpClient,
    private val plain: OkHttpClient,
    private val token: InstallToken,
    backend: String,
    private val appVersion: String,
    uploadTimeout: Duration = UPLOAD_TIMEOUT,
) : TranscriptUploads {
    private val uploading = withInstall.newBuilder().callTimeout(uploadTimeout.toJavaDuration()).build()

    private val transcripts = "${backend.trimEnd('/')}/call_transcripts"

    override suspend fun upload(call: PastCall): ServerAnswer =
        uploading.newCall(Request.Builder().url(transcripts).post(body(call).toString().toRequestBody(JSON)).build()).answer { code ->
            when (code) {
                in STORED -> ServerAnswer.Done
                in REFUSED -> ServerAnswer.Refused("http_$code")
                else -> ServerAnswer.Failed("http_$code")
            }
        }

    override suspend fun delete(started: Instant): ServerAnswer = deleting("$transcripts/${callId(started)}")

    override suspend fun deleteAll(): ServerAnswer = deleting(transcripts)

    private suspend fun deleting(url: String): ServerAnswer {
        val stored = try {
            withContext(Dispatchers.IO) { token.stored() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ServerAnswer.Failed("install token not read: ${e::class.simpleName}")
        } ?: return ServerAnswer.Done
        val (name, value) = BearerHeader.header(stored)
        val request = Request.Builder().url(url).delete().header(name, value).build()
        return plain.newCall(request).answer { code -> if (code in GONE) ServerAnswer.Done else ServerAnswer.Failed("http_$code") }
    }

    private fun body(call: PastCall): JsonObject = buildJsonObject {
        put("call_id", callId(call.started))
        put("started_at", call.started.toString())
        put("length_ms", call.length.inWholeMilliseconds)
        put("app_version", appVersion)
        put("platform", Platform.Android.wire)
        put("tools", buildJsonArray { call.tools.forEach { add(it) } })
        put("turns", buildJsonArray { call.lines.forEach { add(turn(it)) } })
    }

    private fun turn(line: PastLine): JsonObject = buildJsonObject {
        put("who", if (line.who == Who.User) "user" else "otto")
        put("at_ms", line.at.inWholeMilliseconds)
        put("text", (line as? PastLine.Said)?.text.orEmpty())
        put("photo", line is PastLine.PhotoSent)
    }

    private fun callId(started: Instant): String = started.toEpochMilliseconds().toString()

    private suspend fun Call.answer(read: (Int) -> ServerAnswer): ServerAnswer = suspendCancellableCoroutine { answered ->
        answered.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onResponse(call: Call, response: Response) = answered.resume(response.use { read(it.code) })

                override fun onFailure(call: Call, e: IOException) = answered.resume(ServerAnswer.Failed("network: ${e::class.simpleName}"))
            },
        )
    }

    private companion object {
        val STORED = setOf(200, 201)
        val REFUSED = setOf(400, 413)
        val GONE = setOf(204, BearerHeader.REFUSED)
        val UPLOAD_TIMEOUT = 20.seconds
        val JSON = "application/json".toMediaType()
    }
}
