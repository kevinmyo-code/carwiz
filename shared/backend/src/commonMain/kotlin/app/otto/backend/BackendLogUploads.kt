package app.otto.backend

import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogLine
import app.otto.garage.LogSent
import app.otto.garage.LogUploads
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendLogUploads(
    private val http: Http,
    private val token: InstallToken,
    backend: String,
    private val appVersion: String,
    private val platform: Platform,
    private val uploadTimeout: Duration = UPLOAD_TIMEOUT,
) : LogUploads {
    private val withInstall = BearerCalls(http, token)

    private val logs = "${backend.trimEnd('/')}/diagnostic_logs"

    override suspend fun upload(batch: LogBatch): LogSent {
        val request = HttpRequest(HttpMethod.Post, logs, json = body(batch).toString(), answer = AnswerUse.StatusOnly)
        val answer = try {
            withTimeoutOrNull(uploadTimeout) { withInstall.send(request) } ?: return LogSent.Failed("no answer in $uploadTimeout")
        } catch (e: TransportException) {
            return LogSent.Failed("network: ${e::class.simpleName}")
        }
        return when (answer.status) {
            in STORED -> LogSent.Stored
            in REFUSED -> LogSent.Refused("http_${answer.status}")
            else -> LogSent.Failed("http_${answer.status}")
        }
    }

    override suspend fun deleteAll(): LogDelete = when (val deleted = deleteWithStoredToken(http, token, logs)) {
        StoredTokenDelete.Gone -> LogDelete.Done
        is StoredTokenDelete.Failed -> LogDelete.Failed(deleted.why)
    }

    private fun body(batch: LogBatch): JsonObject = buildJsonObject {
        put("batch_id", batch.id)
        put("app_version", appVersion)
        put("platform", platform.wire)
        put("dropped", batch.dropped)
        put("lines", buildJsonArray { batch.lines.forEach { add(line(it)) } })
    }

    private fun line(line: LogLine): JsonObject = buildJsonObject {
        put("at", line.at.toString())
        put("topic", line.topic.name.lowercase())
        put("line", line.text)
    }

    private companion object {
        val STORED = setOf(200, 201)
        val REFUSED = setOf(400, 413, 429)
        val UPLOAD_TIMEOUT = 20.seconds
    }
}
