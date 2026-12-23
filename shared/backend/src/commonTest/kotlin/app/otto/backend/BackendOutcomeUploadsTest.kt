package app.otto.backend

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.FixGrade
import app.otto.garage.FixProof
import app.otto.garage.FixResult
import app.otto.garage.GuessOrigin
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeStage
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import app.otto.voice.PastCall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class BackendOutcomeUploadsTest {
    private val http = FakeHttp()
    private val token = InstallToken(MemoryTokenStore("install-token"), registrations()) { error("no registration in this test") }
    private val uploads = BackendOutcomeUploads(http, token, "https://otto.test/", appVersion = "0.5.0", Platform.Android)
    private val outcome = DiagnosisOutcome(
        id = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35",
        car = CarDetails("Toyota", "Corolla", 2014, Engine.Combustion(1.8, 4), Fuel.Gasoline),
        codes = setOf(DtcCode.parse("P0171")!!),
        symptom = null,
        ranked = listOf(RepairKind.VacuumLeak, RepairKind.MafSensor),
        stage = OutcomeStage.Judged(RepairKind.MafSensor, FixResult.Confirmed, FixProof.Scan, daysToResult = 15),
        grade = FixGrade.Gold,
    )

    private suspend fun sentBody(outcome: DiagnosisOutcome): JsonObject {
        http.answer(201)
        uploads.upload(outcome)
        return Json.parseToJsonElement(checkNotNull(http.sent.last().json)).jsonObject
    }

    @Test
    fun aCaseIsPutUnderItsIdWithTheCarWithoutAVinAndTheInstallToken() = runTest {
        http.answer(201)

        assertEquals(OutcomeSent.Stored, uploads.upload(outcome))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Put to "https://otto.test/diagnosis_outcomes/7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35", sent.method to sent.url)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
        val expected = Json.parseToJsonElement(
            """
            {"car":{"year":2014,"make":"Toyota","model":"Corolla","engine_liters":1.8,"fuel":"Gasoline"},
             "codes":["P0171"],"symptom":null,"ranked":["vacuum_leak","maf_sensor"],"result":"confirmed","fixed":"maf_sensor",
             "proof":"scan","days_to_result":15,"grade":"gold","app_version":"0.5.0","platform":"android"}
            """,
        )
        assertEquals(expected, Json.parseToJsonElement(checkNotNull(sent.json)))
    }

    @Test
    fun eachStageSaysWhatWasFixedHowItIsKnownAndHowLongItTook() = runTest {
        val stages = mapOf(
            OutcomeStage.Open to """{"result":"open","fixed":null,"proof":null,"days_to_result":null}""",
            OutcomeStage.Fixed(RepairKind.MafSensor, driverSaysItWorked = false) to """{"result":"fixed","fixed":"maf_sensor","proof":null,"days_to_result":null}""",
            OutcomeStage.Fixed(RepairKind.MafSensor, driverSaysItWorked = true) to """{"result":"fixed","fixed":"maf_sensor","proof":"driver","days_to_result":null}""",
            OutcomeStage.Judged(RepairKind.MafSensor, FixResult.Failed, FixProof.Driver, 0) to """{"result":"failed","fixed":"maf_sensor","proof":"driver","days_to_result":0}""",
        )
        stages.forEach { (stage, expected) ->
            val body = sentBody(outcome.copy(stage = stage))
            assertEquals(Json.parseToJsonElement(expected).jsonObject, body.filterKeys { it in setOf("result", "fixed", "proof", "days_to_result") }, expected)
        }
    }

    @Test
    fun aGradeIsSentByNameAndACaseWithoutOneLeavesTheFieldOut() = runTest {
        val grades = mapOf(FixGrade.Gold to "gold", FixGrade.Silver to "silver", FixGrade.Bronze to "bronze", FixGrade.SetAside to "set_aside")
        assertEquals(grades, FixGrade.entries.associateWith { grade -> (sentBody(outcome.copy(grade = grade))["grade"] as JsonPrimitive).content })
        assertEquals(false, "grade" in sentBody(outcome.copy(grade = null)))
    }

    @Test
    fun aCaseNamesItsCallAsTheCallsTextDoesAndTheVersionThatGuessed() = runTest {
        val started = Instant.parse("2026-12-14T09:00:00.250Z")
        http.answer(201)
        BackendTranscriptUploads(http, token, "https://otto.test/", appVersion = "0.5.0", Platform.Android).upload(PastCall(started, "Corolla", 95.seconds, emptyList()))
        val text = Json.parseToJsonElement(checkNotNull(http.sent.last().json)).jsonObject
        val case = sentBody(outcome.copy(origin = GuessOrigin("0.4.9", started)))
        assertEquals(text["call_id"], case["call_id"])
        assertEquals(listOf("0.4.9", "0.5.0"), listOf("guess_version", "app_version").map { (case[it] as JsonPrimitive).content })
    }

    @Test
    fun aCaseWhoseCallIsNotSharedLeavesTheCallOut() = runTest {
        val case = sentBody(outcome.copy(origin = GuessOrigin("0.4.9", call = null)))
        assertEquals(setOf("guess_version"), case.keys intersect setOf("call_id", "guess_version"))
    }

    @Test
    fun aProblemWithNoCodeSendsItsSymptomAndNoCodes() = runTest {
        val body = sentBody(outcome.copy(codes = emptySet(), symptom = Symptom.Leak, stage = OutcomeStage.Open))
        assertEquals(JsonArray(emptyList()), body["codes"])
        assertEquals(JsonPrimitive("leak"), body["symptom"])
    }

    @Test
    fun aCarWithNoDetailsSendsNulls() = runTest {
        val body = sentBody(outcome.copy(car = CarDetails.None))
        assertEquals(Json.parseToJsonElement("""{"year":null,"make":null,"model":null,"engine_liters":null,"fuel":null}"""), body["car"])
    }

    @Test
    fun aReplacementIsStoredABadBodyIsRefusedAndAnythingElseIsTriedLaterEvenOnABackendWithoutTheRoute() = runTest {
        listOf(200 to OutcomeSent.Stored, 400 to OutcomeSent.Refused("http_400"), 404 to OutcomeSent.Failed("http_404"), 429 to OutcomeSent.Failed("http_429"), 500 to OutcomeSent.Failed("http_500"))
            .forEach { (status, expected) ->
                http.answer(status)
                assertEquals(expected, uploads.upload(outcome), status.toString())
            }
    }

    @Test
    fun aDroppedConnectionOrNoAnswerFails() = runTest {
        http.unreachable = true
        assertIs<OutcomeSent.Failed>(uploads.upload(outcome))

        val silent = BackendOutcomeUploads({ awaitCancellation() }, token, "https://otto.test", "0.5.0", Platform.Iphone, uploadTimeout = 5.seconds)
        assertEquals(OutcomeSent.Failed("no answer in 5s"), silent.upload(outcome))
    }
}
