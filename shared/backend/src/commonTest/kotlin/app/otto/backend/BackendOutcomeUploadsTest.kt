package app.otto.backend

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.FixResult
import app.otto.garage.OutcomeSent
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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
        ranked = listOf(RepairKind.VacuumLeak, RepairKind.MafSensor),
        fixed = RepairKind.MafSensor,
        result = FixResult.Confirmed,
        daysToResult = 15,
    )

    @Test
    fun anOutcomePostsTheCarWithoutAVinTheCodesTheRankingAndTheResultWithTheInstallToken() = runTest {
        http.answer(201)

        assertEquals(OutcomeSent.Stored, uploads.upload(outcome))
        val sent = http.sent.single()
        assertEquals("https://otto.test/diagnosis_outcomes", sent.url)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
        val expected = Json.parseToJsonElement(
            """
            {"outcome_id":"7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35",
             "car":{"year":2014,"make":"Toyota","model":"Corolla","engine_liters":1.8,"fuel":"Gasoline"},
             "codes":["P0171"],"ranked":["vacuum_leak","maf_sensor"],"fixed":"maf_sensor","result":"confirmed",
             "days_to_result":15,"app_version":"0.5.0","platform":"android"}
            """,
        )
        assertEquals(expected, Json.parseToJsonElement(checkNotNull(sent.json)))
    }

    @Test
    fun aFailedFixWithNoCarDetailsSendsNulls() = runTest {
        http.answer(201)

        uploads.upload(outcome.copy(car = CarDetails.None, result = FixResult.Failed))

        val body = Json.parseToJsonElement(checkNotNull(http.sent.single().json)).jsonObject
        assertEquals(Json.parseToJsonElement("""{"year":null,"make":null,"model":null,"engine_liters":null,"fuel":null}"""), body["car"])
        assertEquals(JsonPrimitive("failed"), body["result"])
    }

    @Test
    fun aRepeatIsStoredABadBodyIsRefusedAndAnythingElseFails() = runTest {
        listOf(200 to OutcomeSent.Stored, 400 to OutcomeSent.Refused("http_400"), 429 to OutcomeSent.Failed("http_429"), 500 to OutcomeSent.Failed("http_500"))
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
