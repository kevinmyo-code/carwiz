package app.otto.backend

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.FixResult
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeUploads
import app.otto.model.CarDetails
import app.otto.model.Engine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendOutcomeUploads(
    http: Http,
    token: InstallToken,
    backend: String,
    private val appVersion: String,
    private val platform: Platform,
    private val uploadTimeout: Duration = UPLOAD_TIMEOUT,
) : OutcomeUploads {
    private val withInstall = BearerCalls(http, token)

    private val outcomes = "${backend.trimEnd('/')}/diagnosis_outcomes"

    override suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent {
        val request = HttpRequest(HttpMethod.Post, outcomes, json = body(outcome).toString(), answer = AnswerUse.StatusOnly)
        val answer = try {
            withTimeoutOrNull(uploadTimeout) { withInstall.send(request) } ?: return OutcomeSent.Failed("no answer in $uploadTimeout")
        } catch (e: TransportException) {
            return OutcomeSent.Failed("network: ${e::class.simpleName}")
        }
        return when (answer.status) {
            in STORED -> OutcomeSent.Stored
            in REFUSED -> OutcomeSent.Refused("http_${answer.status}")
            else -> OutcomeSent.Failed("http_${answer.status}")
        }
    }

    private fun body(outcome: DiagnosisOutcome): JsonObject = buildJsonObject {
        put("outcome_id", outcome.id)
        put("car", car(outcome.car))
        put("codes", buildJsonArray { outcome.codes.forEach { add(it.value) } })
        put("ranked", buildJsonArray { outcome.ranked.forEach { add(it.wire) } })
        put("fixed", outcome.fixed.wire)
        put("result", RESULTS.getValue(outcome.result))
        put("days_to_result", outcome.daysToResult)
        put("app_version", appVersion)
        put("platform", platform.wire)
    }

    private fun car(car: CarDetails): JsonObject = buildJsonObject {
        put("year", car.year)
        put("make", car.make)
        put("model", car.model)
        put("engine_liters", (car.engine as? Engine.Combustion)?.liters)
        put("fuel", car.fuel?.name)
    }

    private companion object {
        val STORED = setOf(200, 201)
        val REFUSED = setOf(400, 413)
        val RESULTS = mapOf(FixResult.Confirmed to "confirmed", FixResult.Failed to "failed")
        val UPLOAD_TIMEOUT = 20.seconds
    }
}
