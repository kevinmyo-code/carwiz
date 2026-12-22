package app.otto.backend

import app.otto.garage.ReportSeal
import app.otto.garage.ReportSealer
import app.otto.garage.SealAnswer
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class BackendReportSealer(private val http: Http, backend: String) : ReportSealer {
    private val root = backend.trimEnd('/')

    override val checkPage: String = "$root/report"

    override suspend fun seal(sha256: String): SealAnswer {
        val body = buildJsonObject { put("sha256", sha256) }
        val answer = try {
            http.send(HttpRequest(HttpMethod.Post, "$root/report_seals", json = body.toString(), readTimeout = ANSWERS_WITHIN))
        } catch (unreachable: TransportException) {
            return SealAnswer.NotSealed("the backend did not answer: ${unreachable.message}")
        } catch (refused: BackendRefused) {
            return SealAnswer.NotSealed(refused.message.orEmpty())
        }
        if (answer.status != SEALED) return SealAnswer.NotSealed("the backend answered ${answer.status} to a report")
        return sealIn(answer.body)?.let(SealAnswer::Sealed) ?: SealAnswer.NotSealed("the backend sent no seal that can be read")
    }

    private fun sealIn(body: String): ReportSeal? = try {
        ((Json.parseToJsonElement(body) as? JsonObject)?.get("seal") as? JsonPrimitive)?.contentOrNull?.let(ReportSeal::of)
    } catch (_: SerializationException) {
        null
    }

    private companion object {
        const val SEALED = 201
        val ANSWERS_WITHIN = 10.seconds
    }
}
