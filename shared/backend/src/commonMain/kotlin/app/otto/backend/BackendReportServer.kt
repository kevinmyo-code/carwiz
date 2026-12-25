package app.otto.backend

import app.otto.voice.Feedback
import app.otto.voice.ReportPost
import app.otto.voice.ReportServer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendReportServer(private val http: Http, backend: String, private val appVersion: String, private val platform: Platform) : ReportServer {
    private val feedback = "${backend.trimEnd('/')}/feedback"

    override suspend fun post(id: String, report: Feedback): ReportPost {
        val answer = try {
            http.send(HttpRequest(HttpMethod.Post, feedback, headers = mapOf(REPORT_ID to id), json = body(report).toString(), answer = AnswerUse.StatusOnly))
        } catch (_: TransportException) {
            return ReportPost.NotNow(UNREACHABLE)
        }
        return when (answer.status) {
            CREATED -> ReportPost.Kept
            in NEVER_TAKEN -> ReportPost.Refused("http_${answer.status}")
            else -> ReportPost.NotNow("http_${answer.status}")
        }
    }

    private fun body(feedback: Feedback): JsonObject = buildJsonObject {
        put("type", feedback.type.wire)
        put("summary", feedback.summary)
        put("user_said", feedback.userSaid)
        put("app_version", appVersion)
        put("platform", platform.wire)
        if (feedback is Feedback.Problem) put("turn_marks", JsonArray(feedback.turnMarks.map(::strings)))
    }

    private fun strings(values: List<String>) = JsonArray(values.map(::JsonPrimitive))

    private companion object {
        const val CREATED = 201
        const val REPORT_ID = "Idempotency-Key"
        val NEVER_TAKEN = setOf(400, 413, 422)
        const val UNREACHABLE = "network"
    }
}
