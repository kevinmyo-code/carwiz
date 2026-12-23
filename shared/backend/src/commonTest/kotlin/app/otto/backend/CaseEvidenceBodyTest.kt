package app.otto.backend

import app.otto.garage.CaseFrame
import app.otto.garage.CaseSnapshot
import app.otto.garage.DiagnosisOutcome
import app.otto.garage.FixGrade
import app.otto.garage.FixProof
import app.otto.garage.FixResult
import app.otto.garage.GuessOrigin
import app.otto.garage.OutcomeEvidence
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeStage
import app.otto.garage.ReadingSummary
import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.RepairKind
import app.otto.model.Transmission
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.OutsideAir
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class CaseEvidenceBodyTest {
    private val http = FakeHttp()
    private val token = InstallToken(MemoryTokenStore("install-token"), registrations()) { error("no registration in this test") }
    private val uploads = BackendOutcomeUploads(http, token, "https://otto.test/", appVersion = "0.9.0", Platform.Android)
    private val p0171 = DtcCode.parse("P0171")!!
    private val asOf = Instant.parse("2027-01-07T18:00:00Z")
    private val before = CaseSnapshot(
        asOf,
        stored = listOf(p0171),
        pending = emptyList(),
        permanent = null,
        frame = CaseFrame(p0171, mapOf(LivePid.EngineSpeed to 812.5)),
        outside = OutsideAir(celsius = -4.0),
        readings = mapOf(LivePid.LongTermFuelTrimBank1 to ReadingSummary(9.0, 13.5, 21.0, 840)),
    )
    private val evidence = OutcomeEvidence(Miles(85_000), Money.ofCents(12_550), setOf(p0171), before, after = null)
    private val outcome = DiagnosisOutcome(
        id = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35",
        car = CarDetails("Toyota", "Corolla", 2014, Engine.Combustion(1.8, 4), Fuel.Gasoline, build = Build(transmission = Transmission(Gearbox.Cvt, null))),
        codes = setOf(p0171),
        symptom = null,
        ranked = listOf(RepairKind.MafSensor),
        stage = OutcomeStage.Judged(RepairKind.MafSensor, FixResult.Failed, FixProof.Scan, daysToResult = 5),
        grade = FixGrade.Gold,
        evidence = evidence,
    )

    private val linked = outcome.copy(origin = GuessOrigin("0.9.0", asOf))

    private fun bodies(): List<JsonObject> = http.sent.map { Json.parseToJsonElement(checkNotNull(it.json)).jsonObject }

    private suspend fun sentEvidence(evidence: OutcomeEvidence, car: CarDetails = outcome.car) = run {
        http.answer(200)
        uploads.upload(outcome.copy(evidence = evidence, car = car))
        bodies().last().getValue("evidence").jsonObject
    }

    @Test
    fun theEvidenceIsSentWithEveryFieldAndNoDate() = runTest {
        val expected = """
            {"gearbox":"Cvt","speeds":null,"miles":85000,"cost_cents":12550,"codes_back":["P0171"],
             "before":{"stored":["P0171"],"pending":[],"permanent":null,"freeze_frame":{"code":"P0171","values":{"EngineSpeed":812.5}},
              "outside_c":-4.0,"pressure_kpa":null,"readings":{"LongTermFuelTrimBank1":{"low":9.0,"middle":13.5,"high":21.0,"samples":840}}},
             "after":null}
            """
        assertEquals(Json.parseToJsonElement(expected), sentEvidence(evidence))
    }

    @Test
    fun aSnapshotThatHoldsNothingAndDetailsNobodyKnowsAreSentAsNull() = runTest {
        val nothing = OutcomeEvidence(miles = null, cost = null, codesBack = emptySet(), before = CaseSnapshot(asOf), after = CaseSnapshot(asOf, stored = emptyList()))
        val expected = """
            {"gearbox":null,"speeds":null,"miles":null,"cost_cents":null,"codes_back":[],"before":null,
             "after":{"stored":[],"pending":null,"permanent":null,"freeze_frame":null,"outside_c":null,"pressure_kpa":null,"readings":null}}
            """
        assertEquals(Json.parseToJsonElement(expected), sentEvidence(nothing, CarDetails.None))
    }

    @Test
    fun aServerThatRefusesTheEvidenceGetsTheCaseOnceMoreWithoutIt() = runTest {
        listOf(400, 413).forEach { refusal ->
            http.sent.clear()
            http.answer(refusal)
            http.answer(201)
            assertEquals(OutcomeSent.Stored, uploads.upload(outcome))
            val (full, bare) = bodies()
            assertEquals(full - "evidence", bare)
        }
    }

    @Test
    fun anOlderServerGetsTheCaseWithoutItsCallAndAnEvenOlderOneWithoutItsEvidenceToo() = runTest {
        listOf(1, 2).forEach { refusals ->
            http.sent.clear()
            repeat(refusals) { http.answer(400) }
            http.answer(201)
            assertEquals(OutcomeSent.Stored, uploads.upload(linked))
            val full = bodies().first()
            val withoutItsCall = JsonObject(full - "call_id" - "guess_version")
            assertEquals(listOf(full, withoutItsCall, withoutItsCall - "evidence").take(refusals + 1), bodies())
            assertTrue(full.keys.containsAll(setOf("evidence", "call_id", "guess_version")), full.keys.toString())
        }
    }

    @Test
    fun aCaseRefusedWithoutItsEvidenceTooIsRefusedAndAServerThatIsDownIsAskedOnce() = runTest {
        http.answer(400)
        http.answer(400)
        assertEquals(OutcomeSent.Refused("http_400"), uploads.upload(outcome))
        assertEquals(2, http.sent.size)

        http.answer(503)
        assertEquals(OutcomeSent.Failed("http_503"), uploads.upload(outcome))
        assertEquals(3, http.sent.size)
    }

    @Test
    fun aServerThatGoesDownBetweenTwoTriesIsNotAskedForAShorterCase() = runTest {
        listOf(0, 1).forEach { refusals ->
            http.sent.clear()
            repeat(refusals) { http.answer(400) }
            http.answer(503)
            assertEquals(OutcomeSent.Failed("http_503"), uploads.upload(linked))
            assertEquals(refusals + 1, http.sent.size)
        }
    }

    @Test
    fun aCaseFromBeforeTheEvidenceLeavesTheFieldOutAndIsRefusedAtOnce() = runTest {
        http.answer(400)
        assertEquals(OutcomeSent.Refused("http_400"), uploads.upload(outcome.copy(evidence = null)))
        assertEquals(false, "evidence" in bodies().single())
        assertEquals(1, http.sent.size)
    }
}
