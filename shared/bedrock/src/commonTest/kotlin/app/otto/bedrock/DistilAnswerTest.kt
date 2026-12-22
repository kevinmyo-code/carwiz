package app.otto.bedrock

import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.model.UserName
import app.otto.voice.CallDiagnosis
import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileChoice
import app.otto.voice.RepairAnswer
import app.otto.voice.RepairBudget
import app.otto.voice.RepairCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class DistilAnswerTest {
    private val misfire = RepairCase(Instant.parse("2026-12-01T09:00:00Z"), CallDiagnosis(listOf("P0302"), listOf(RepairKind.IgnitionCoil)), RepairKind.IgnitionCoil)
    private val leak = RepairCase(Instant.parse("2026-12-02T09:00:00Z"), CallDiagnosis(emptyList(), listOf(RepairKind.OilPanGasket), Symptom.Leak))

    private fun of(answer: String) = DistilAnswer.of(Json.parseToJsonElement(answer).jsonObject, listOf(misfire, leak))

    @Test
    fun everyActionInTheAnswerBecomesItsChange() {
        val answer = of(
            """{"note": "Talked about the shake", "changes": [
                {"action": "learn", "kind": "car", "text": "Parks outside"},
                {"action": "replace", "id": "1-0", "text": "Shakes above 65 mph"},
                {"action": "mentioned", "id": "1-2"},
                {"action": "resolve", "id": "1-1"}
            ]}""",
        )
        val changes = listOf(
            MemoryChange.Learn(MemoryKind.AboutCar, "Parks outside"),
            MemoryChange.Replace(MemoryId("1-0"), "Shakes above 65 mph"),
            MemoryChange.Mentioned(MemoryId("1-2")),
            MemoryChange.Resolve(MemoryId("1-1")),
        )
        assertEquals(Distilled.Changes("Talked about the shake", changes), answer)
    }

    @Test
    fun anIssueKeepsTheQuestionToOpenTheNextCallWith() {
        val answer = of(
            """{"note": "n", "changes": [
                {"action": "learn", "kind": "issue", "text": "Runs cold", "ask": "Did you get that thermostat sorted?"},
                {"action": "replace", "id": "1-0", "text": "Shakes above 65 mph", "ask": "Is it still shaking?"}
            ]}""",
        )
        val changes = listOf(
            MemoryChange.Learn(MemoryKind.OpenIssue, "Runs cold", "Did you get that thermostat sorted?"),
            MemoryChange.Replace(MemoryId("1-0"), "Shakes above 65 mph", "Is it still shaking?"),
        )
        assertEquals(changes, answer?.changes)
    }

    @Test
    fun aDiagnosisKeepsTheCodesAndTheRankedKindsInOttosOrder() {
        val answer = of("""{"note": "n", "changes": [], "diagnosis": {"codes": ["P0171", "p0174 "], "kinds": ["vacuum_leak", "maf_sensor", "fuel_pressure"]}}""")
        assertEquals(CallDiagnosis(listOf("P0171", "P0174"), listOf(RepairKind.VacuumLeak, RepairKind.MafSensor, RepairKind.FuelPressure)), answer?.diagnosis)
    }

    @Test
    fun aProblemWithNoCodeKeepsItsSymptomAndACodeWinsOverOne() {
        val noCode = of("""{"note": "n", "changes": [], "diagnosis": {"symptom": "leak", "kinds": ["valve_cover_gasket", "oil_pan_gasket"]}}""")
        assertEquals(CallDiagnosis(emptyList(), listOf(RepairKind.ValveCoverGasket, RepairKind.OilPanGasket), Symptom.Leak), noCode?.diagnosis)
        val both = of("""{"note": "n", "changes": [], "diagnosis": {"codes": ["P0302"], "symptom": "vibration", "kinds": ["ignition_coil"]}}""")
        assertEquals(CallDiagnosis(listOf("P0302"), listOf(RepairKind.IgnitionCoil)), both?.diagnosis)
        assertNull(of("""{"note": "n", "changes": [], "diagnosis": {"codes": [], "symptom": "bad vibes", "kinds": ["ignition_coil"]}}""")?.diagnosis)
    }

    @Test
    fun eachRepairAnswersTheDiagnosisWithItsNumber() {
        val answer = of(
            """{"note": "n", "changes": [], "repairs": [
                {"number": 2, "kind": "oil_pan_gasket", "worked": "not_sure"},
                {"number": 1, "kind": "ignition_coil", "worked": "yes"}
            ]}""",
        )
        val repairs = listOf(RepairAnswer(leak, RepairKind.OilPanGasket, RepairWorked.NotSure), RepairAnswer(misfire, RepairKind.IgnitionCoil, RepairWorked.Yes))
        assertEquals(repairs, answer?.repairs)
    }

    @Test
    fun aDiagnosisWithNoNewsHasNoRepairAnswer() {
        val answer = of("""{"note": "n", "changes": [], "repairs": [{"number": 1, "worked": "no_news"}, {"number": 2, "kind": "oil_pan_gasket", "worked": "no_news"}]}""")
        assertEquals(emptyList(), answer?.repairs)
    }

    @Test
    fun anAnswerWithNoKindIsAboutTheRepairAlreadyRecorded() {
        val answer = of("""{"note": "n", "changes": [], "repairs": [{"number": 1, "worked": "yes"}, {"number": 2, "worked": "yes"}]}""")
        assertEquals(listOf(RepairAnswer(misfire, RepairKind.IgnitionCoil, RepairWorked.Yes)), answer?.repairs)
    }

    @Test
    fun aRepairThatNamesNoListedDiagnosisOrNoKnownKindOrAnswerIsDropped() {
        val answer = of(
            """{"note": "n", "changes": [], "repairs": [
                {"number": 0, "kind": "ignition_coil", "worked": "yes"},
                {"number": 3, "kind": "ignition_coil", "worked": "yes"},
                {"number": "1", "kind": "ignition_coil", "worked": "yes"},
                {"kind": "ignition_coil", "worked": "yes"},
                {"number": 1, "kind": "flux_capacitor", "worked": "yes"},
                {"number": 1, "kind": "ignition_coil", "worked": "maybe"},
                "1",
                {"number": 1, "kind": "ignition_coil", "worked": "no"},
                {"number": 1, "kind": "spark_plugs", "worked": "yes"}
            ]}""",
        )
        assertEquals(listOf(RepairAnswer(misfire, RepairKind.IgnitionCoil, RepairWorked.No)), answer?.repairs)
        assertEquals(emptyList(), of("""{"note": "n", "changes": [], "repairs": "none"}""")?.repairs)
    }

    @Test
    fun anAnswerWithNoDiagnosisHasNone() {
        assertNull(of("""{"note": "n", "changes": []}""")?.diagnosis)
        assertNull(of("""{"note": "n", "changes": [], "diagnosis": null}""")?.diagnosis)
    }

    @Test
    fun anUnknownKindOrABadCodeIsDroppedAndTheRestKept() {
        val answer = of("""{"note": "n", "changes": [], "diagnosis": {"codes": ["P0171", "the lean one", 171], "kinds": ["flux_capacitor", "vacuum_leak", 3]}}""")
        assertEquals(CallDiagnosis(listOf("P0171"), listOf(RepairKind.VacuumLeak)), answer?.diagnosis)
    }

    @Test
    fun aDiagnosisWithNoKnownKindOrNoCodeIsLeftOutButTheMemoryIsStillRead() {
        val memoryOnly = Distilled.Changes("n", emptyList())
        assertEquals(memoryOnly, of("""{"note": "n", "changes": [], "diagnosis": {"codes": ["P0171"], "kinds": ["flux_capacitor"]}}"""))
        assertEquals(memoryOnly, of("""{"note": "n", "changes": [], "diagnosis": {"codes": ["lean"], "kinds": ["vacuum_leak"]}}"""))
        assertEquals(memoryOnly, of("""{"note": "n", "changes": [], "diagnosis": "P0171"}"""))
    }

    @Test
    fun aDiagnosisKeepsAtMostFiveKinds() {
        val answer = of("""{"note": "n", "changes": [], "diagnosis": {"codes": ["P0300"], "kinds": ["spark_plugs", "ignition_coil", "vacuum_leak", "fuel_injector", "maf_sensor", "engine_mechanical"]}}""")
        assertEquals(CallDiagnosis.MOST_KINDS, answer?.diagnosis?.kinds?.size)
        assertEquals(RepairKind.SparkPlugs, answer?.diagnosis?.kinds?.first())
    }

    @Test
    fun anAnswerWithNoChangesListIsUnreadable() {
        assertNull(of("""{"note": "n"}"""))
        assertNull(of("""{"note": "n", "changes": "none"}"""))
    }

    @Test
    fun aChangeWithNoIdOrAnUnknownActionMakesTheWholeAnswerUnreadable() {
        assertNull(of("""{"note": "n", "changes": [{"action": "resolve"}]}"""))
        assertNull(of("""{"note": "n", "changes": [{"action": "forget", "id": "1-0"}]}"""))
    }

    @Test
    fun aNameOrADeclineInTheAnswerBecomesTheUsersName() {
        assertEquals(UserName.Known("Sam"), of("""{"note": "n", "changes": [], "user_name": " Sam "}""")?.name)
        assertEquals(UserName.Declined, of("""{"note": "n", "changes": [], "name_declined": true}""")?.name)
        assertNull(of("""{"note": "n", "changes": []}""")?.name)
        assertNull(of("""{"note": "n", "changes": [], "user_name": null}""")?.name)
        assertNull(of("""{"note": "n", "changes": [], "user_name": "${"x".repeat(UserName.MOST_CHARS + 1)}"}""")?.name)
    }

    @Test
    fun eachProfileFieldInTheAnswerBecomesItsChoice() {
        val answer = of("""{"note": "n", "changes": [], "profile": {"hands_on": "does_repairs", "answer_style": "short", "tools": null}}""")
        assertEquals(listOf(ProfileChoice.DoesRepairs, ProfileChoice.Short), answer?.profile)
    }

    @Test
    fun anAnswerWithNoProfileSetsNoField() {
        assertEquals(emptyList(), of("""{"note": "n", "changes": []}""")?.profile)
    }

    @Test
    fun anUnknownFieldOrValueMakesTheAnswerUnreadable() {
        assertNull(of("""{"note": "n", "changes": [], "profile": {"hands_on": "astronaut"}}"""))
        assertNull(of("""{"note": "n", "changes": [], "profile": {"hands_on": "shop"}}"""))
        assertNull(of("""{"note": "n", "changes": [], "profile": {"health": "fine"}}"""))
        assertNull(of("""{"note": "n", "changes": [], "profile": "does_repairs"}"""))
    }

    @Test
    fun aBudgetAndAShopInTheAnswerBecomeProfileFields() {
        val answer = of("""{"note": "n", "changes": [], "profile": {"repair_budget": 500, "preferred_shop": {"name": " Joe's Garage ", "place": "Springfield"}}}""")
        assertEquals(listOf(RepairBudget(500), PreferredShop("Joe's Garage", "Springfield")), answer?.profile)
        val noPlace = of("""{"note": "n", "changes": [], "profile": {"preferred_shop": {"name": "Joe's Garage", "place": " "}}}""")
        assertEquals(listOf(PreferredShop("Joe's Garage", null)), noPlace?.profile)
    }

    @Test
    fun aBudgetThatIsNotAWholeNumberAboveZeroOrAShopWithNoNameMakesTheAnswerUnreadable() {
        val broken = listOf(
            """{"repair_budget": 0}""",
            """{"repair_budget": -200}""",
            """{"repair_budget": 499.5}""",
            """{"repair_budget": "500"}""",
            """{"preferred_shop": {"place": "Springfield"}}""",
            """{"preferred_shop": {"name": "  "}}""",
            """{"preferred_shop": "Joe's Garage"}""",
        )
        broken.forEach { assertNull(of("""{"note": "n", "changes": [], "profile": $it}"""), it) }
    }
}
