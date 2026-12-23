package app.otto.backend

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.FixProof
import app.otto.garage.FixResult
import app.otto.garage.GuessOrigin
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeStage
import app.otto.garage.OutcomeUploads
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.RepairKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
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
        val bodies = fullestFirst(outcome)
        bodies.dropLast(1).forEach { body ->
            val sent = put(outcome.id, body)
            if (sent !is OutcomeSent.Refused) return sent
        }
        return put(outcome.id, bodies.last())
    }

    private fun fullestFirst(outcome: DiagnosisOutcome): List<JsonObject> {
        val evidence = outcome.evidence?.let { buildJsonObject { put("evidence", caseEvidence(it, outcome.car.build.transmission)) } }
        return listOfNotNull(evidence, outcome.origin?.let(::body)).runningFold(body(outcome)) { body, added -> JsonObject(body + added) }.reversed()
    }

    private suspend fun put(id: String, body: JsonObject): OutcomeSent {
        val request = HttpRequest(HttpMethod.Put, "$outcomes/$id", json = body.toString(), answer = AnswerUse.StatusOnly)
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
        put("car", car(outcome.car))
        put("codes", buildJsonArray { outcome.codes.forEach { add(it.value) } })
        put("symptom", outcome.symptom?.wire)
        put("ranked", buildJsonArray { outcome.ranked.forEach { add(it.wire) } })
        stage(outcome.stage)
        outcome.grade?.let { put("grade", it.wire) }
        put("app_version", appVersion)
        put("platform", platform.wire)
    }

    private fun body(origin: GuessOrigin): JsonObject = buildJsonObject {
        origin.call?.let { put("call_id", callId(it)) }
        put("guess_version", origin.appVersion)
    }

    private fun JsonObjectBuilder.stage(stage: OutcomeStage) = when (stage) {
        OutcomeStage.Open -> result("open", fixed = null, proof = null, days = null)
        is OutcomeStage.Fixed -> result("fixed", stage.kind, FixProof.Driver.takeIf { stage.driverSaysItWorked }, days = null)
        is OutcomeStage.Judged -> result(RESULTS.getValue(stage.result), stage.kind, stage.proof, stage.daysToResult)
    }

    private fun JsonObjectBuilder.result(result: String, fixed: RepairKind?, proof: FixProof?, days: Long?) {
        put("result", result)
        put("fixed", fixed?.wire)
        put("proof", proof?.let(PROOFS::getValue))
        put("days_to_result", days)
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
        val PROOFS = mapOf(FixProof.Scan to "scan", FixProof.Driver to "driver")
        val UPLOAD_TIMEOUT = 20.seconds
    }
}
