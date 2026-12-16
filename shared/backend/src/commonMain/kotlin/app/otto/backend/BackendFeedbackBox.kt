package app.otto.backend

import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendFeedbackBox(private val http: Http, backend: String, private val appVersion: String, private val platform: Platform) : FeedbackBox {
    private val feedback = "${backend.trimEnd('/')}/feedback"

    override suspend fun send(feedback: Feedback): FeedbackSent {
        val answer = try {
            http.send(HttpRequest(HttpMethod.Post, this.feedback, json = body(feedback).toString(), answer = AnswerUse.StatusOnly))
        } catch (_: TransportException) {
            return FeedbackSent.Failed(UNREACHABLE)
        }
        return if (answer.status == CREATED) FeedbackSent.Sent else FeedbackSent.Failed("http_${answer.status}")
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
        const val UNREACHABLE = "network"
    }
}
